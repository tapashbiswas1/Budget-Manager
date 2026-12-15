import urllib.request
import os
import json
import time

# Create guest account
acc_req = urllib.request.Request("https://api.gofile.io/accounts", data=b"", headers={"User-Agent": "Mozilla/5.0"}, method="POST")
with urllib.request.urlopen(acc_req) as resp:
    acc_data = json.loads(resp.read().decode())
    token = acc_data["data"]["token"]
    print("Token:", token)

apk_path = "./app/build/outputs/apk/debug/app-debug.apk"
server = "store-eu-par-3"
url = f"https://{server}.gofile.io/contents/uploadfile"

# Upload using curl with speed limit or timeout protection
cmd = f'curl -m 180 --retry 2 -H "Authorization: Bearer {token}" -F "file=@{apk_path}" {url}'
print("Executing upload to", server)
os.system(cmd)
