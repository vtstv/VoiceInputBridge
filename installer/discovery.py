# © Murr · https://github.com/vtstv
"""Local discovery only. No port sweeps, automatic ADB connections or URL fetches."""
import ipaddress
import re
import select
import socket
import struct
import sys
import time

from local_state import private_ip


def interfaces():
    addresses = {"0.0.0.0"}
    try:
        addresses.update(socket.gethostbyname_ex(socket.gethostname())[2])
    except OSError:
        pass
    if sys.platform.startswith("linux"):
        import fcntl
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
            for _, name in socket.if_nameindex():
                try:
                    info = fcntl.ioctl(sock, 0x8915, struct.pack("256s", name.encode()[:15]))
                    addresses.add(socket.inet_ntoa(info[20:24]))
                except OSError:
                    pass
    return sorted(addr for addr in addresses if addr == "0.0.0.0" or private_ip(addr))


def queries():
    for target in ("service", "device"):
        st = "urn:dial-multiscreen-org:" + target + ":dial:1"
        yield (("239.255.255.250", 1900),
               ('M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\n'
                'MAN: "ssdp:discover"\r\nMX: 1\r\nST: ' + st + '\r\n\r\n').encode())
    for name in ("_amzn-wplay", "_amazon-fos", "_googlecast", "_airplay"):
        labels = (name, "_tcp", "local")
        q = b"".join(bytes([len(c)]) + c.encode() for c in labels)
        yield (("224.0.0.251", 5353), struct.pack("!6H", 0, 0, 1, 0, 0, 0)
               + q + struct.pack("!BHH", 0, 12, 0x8001))


def classify(packet, port):
    data = packet.lower()
    fire = re.search(rb"fire[ -]?tv|_amzn-wplay|_amazon-fos|\baft[a-z0-9]{2,10}\b", data)
    if port == 5353 and len(data) >= 12 and packet[2] & 128 and fire:
        return "Fire TV"
    if data.startswith(b"http/1.1 200") and b"urn:dial-multiscreen-org:" in data:
        return "Fire TV" if fire else "DIAL"
    return None


def discover():
    found = {}
    sockets = []
    try:
        for address in interfaces():
            sock = None
            try:
                sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
                sock.setblocking(False)
                sock.setsockopt(socket.IPPROTO_IP, socket.IP_MULTICAST_TTL, 1)
                sock.setsockopt(socket.IPPROTO_IP, socket.IP_MULTICAST_IF, socket.inet_aton(address))
                sock.bind((address, 0))
                sockets.append(sock)
            except OSError:
                if sock is not None:
                    sock.close()
        for _ in range(2):
            for sock in sockets:
                for destination, packet in queries():
                    try:
                        sock.sendto(packet, destination)
                    except OSError:
                        continue
            end = time.monotonic() + 1.65
            while sockets and time.monotonic() < end:
                ready, _, _ = select.select(sockets, [], [], max(0, end - time.monotonic()))
                for sock in ready:
                    try:
                        packet, (ip, port) = sock.recvfrom(8192)
                    except OSError:
                        continue
                    label = classify(packet, port)
                    if label and private_ip(ip) and found.get(ip) != "Fire TV":
                        found[ip] = label
    finally:
        for sock in sockets:
            sock.close()
    return sorted(found.items(), key=lambda item: (item[1] != "Fire TV", ipaddress.IPv4Address(item[0])))
