import urllib.request
import os
import json

apk_path = "./app/build/outputs/apk/debug/app-debug.apk"
file_size = os.path.getsize(apk_path)
print("File size:", file_size)

# Create guest account
acc_req = urllib.request.Request("https://api.gofile.io/accounts", data=b"", headers={"User-Agent": "Mozilla/5.0"}, method="POST")
with urllib.request.urlopen(acc_req) as resp:
    acc_data = json.loads(resp.read().decode())
    token = acc_data["data"]["token"]
    print("Token obtained:", token)

# Gofile supports chunked uploads!
# Let's see: if we split into 5MB chunks:
CHUNK_SIZE = 5 * 1024 * 1024
total_chunks = (file_size + CHUNK_SIZE - 1) // CHUNK_SIZE
print(f"Uploading in {total_chunks} chunks...")

server = "store-eu-par-4"
with open(apk_path, "rb") as f:
    for chunk_idx in range(total_chunks):
        chunk_data = f.read(CHUNK_SIZE)
        boundary = "---------------------------974767299852498929531610575"
        
        body = bytearray()
        
        def add_field(name, val):
            body.extend(f"--{boundary}\r\n".encode())
            body.extend(f'Content-Disposition: form-data; name="{name}"\r\n\r\n'.encode())
            body.extend(f"{val}\r\n".encode())
            
        add_field("chunkIdx", str(chunk_idx))
        add_field("totalChunks", str(total_chunks))
        add_field("fileName", "app-debug.apk")
        
        body.extend(f"--{boundary}\r\n".encode())
        body.extend(f'Content-Disposition: form-data; name="file"; filename="blob"\r\n'.encode())
        body.extend(b"Content-Type: application/octet-stream\r\n\r\n")
        body.extend(chunk_data)
        body.extend(f"\r\n--{boundary}--\r\n".encode())
        
        url = f"https://{server}.gofile.io/contents/uploadfile"
        req = urllib.request.Request(url, data=bytes(body))
        req.add_header("Authorization", f"Bearer {token}")
        req.add_header("Content-Type", f"multipart/form-data; boundary={boundary}")
        req.add_header("User-Agent", "Mozilla/5.0")
        
        print(f"Uploading chunk {chunk_idx + 1}/{total_chunks} ({len(chunk_data)} bytes)...")
        with urllib.request.urlopen(req, timeout=60) as resp:
            res = resp.read().decode()
            print(f"Chunk {chunk_idx + 1} response: {res[:200]}")
            if chunk_idx == total_chunks - 1:
                final_json = json.loads(res)
                download_page = final_json.get("data", {}).get("downloadPage")
                print("SUCCESS! DOWNLOAD PAGE:", download_page)
