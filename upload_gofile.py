import urllib.request
import os
import json

token = "LUKaviVAmrPqa9YutxV5M1Hdc3z9ib2P"
server = "store-eu-par-2"
file_path = "./app/build/outputs/apk/debug/app-debug.apk"
boundary = "----WebKitFormBoundaryXABC1234567890"

with open(file_path, "rb") as f:
    file_bytes = f.read()

body = bytearray()
body.extend(f"--{boundary}\r\n".encode())
body.extend(f'Content-Disposition: form-data; name="file"; filename="app-debug.apk"\r\n'.encode())
body.extend(b"Content-Type: application/vnd.android.package-archive\r\n\r\n")
body.extend(file_bytes)
body.extend(f"\r\n--{boundary}--\r\n".encode())

url = f"https://{server}.gofile.io/contents/uploadfile"
req = urllib.request.Request(url, data=bytes(body))
req.add_header("Authorization", f"Bearer {token}")
req.add_header("Content-Type", f"multipart/form-data; boundary={boundary}")
req.add_header("User-Agent", "Mozilla/5.0")

print("Posting bytes...")
try:
    with urllib.request.urlopen(req, timeout=120) as resp:
        result = resp.read().decode()
        print("RESULT:", result)
except Exception as e:
    print("Error:", e)
