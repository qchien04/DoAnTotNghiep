import argparse
import datetime
import io
import json
import os
import random
import threading
import time
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor, as_completed
from PIL import Image, ImageDraw
import requests

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
ROOT_DIR = os.path.dirname(SCRIPT_DIR)
PROVINCES_JSON = os.path.join(ROOT_DIR, "frontend", "src", "shared", "constants", "vietnam_provinces.json")
WARDS_JSON = os.path.join(ROOT_DIR, "frontend", "src", "shared", "constants", "vietnam_wards.json")
ROOM_IMAGES_DIR = os.path.join(ROOT_DIR, "AI-Room-Image", "combined_dataset", "train", "room")
EXTRA_IMAGES_DIR = os.path.join(ROOT_DIR, "AI-Room-Image", "combined_dataset", "val", "room")
ERR_JSONL = os.path.join(SCRIPT_DIR, "api_errors.jsonl")
ERR_MD = os.path.join(SCRIPT_DIR, "api_errors.md")

AMENITIES_POOL = [
    "Điều hòa", "Nóng lạnh", "Tủ lạnh", "Máy giặt", "Giường nệm",
    "Tủ quần áo", "Kệ bếp / Bếp nấu", "Ban công / Cửa sổ", "Vệ sinh khép kín",
    "Wi-Fi tốc độ cao", "Chỗ để xe", "Thang máy", "Khóa vân tay / Camera", "Giờ giấc tự do",
]

STREET_NAMES_HN = [
    "Xuân Thủy", "Cầu Giấy", "Hồ Tùng Mậu", "Trần Duy Hưng", "Nguyễn Chí Thanh",
    "Láng Hạ", "Thái Hà", "Chùa Bộc", "Tây Sơn", "Giải Phóng", "Trường Chinh",
    "Nguyễn Trãi", "Lê Văn Lương", "Tố Hữu", "Quang Trung", "Phạm Văn Đồng",
    "Mỹ Đình", "Định Công", "Minh Khai", "Hoàng Quốc Việt", "Nguyễn Văn Cừ",
]
STREET_NAMES_OTHER = [
    "Nguyễn Văn Linh", "Lê Lợi", "Hai Bà Trưng", "Cách Mạng Tháng 8",
    "Nguyễn Thị Minh Khai", "Điện Biên Phủ", "Trần Phú", "Hùng Vương", "Nguyễn Huệ",
]

LAST_NAMES = ["Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Vũ", "Đặng", "Bùi", "Đỗ", "Ngô", "Dương", "Lý"]
MID_NAMES = ["Văn", "Minh", "Quang", "Đức", "Thị", "Ngọc", "Thu", "Thanh", "Tuấn", "Gia"]
FIRST_NAMES = ["An", "Bình", "Chi", "Dũng", "Giang", "Hà", "Hải", "Huy", "Hương", "Khánh", "Linh", "Long", "Mai", "Minh", "Nam", "Ngọc", "Phúc", "Phương", "Quân", "Thảo", "Trang", "Trung", "Tú", "Vy"]


class ErrorLogger:
    def __init__(self, jsonl_path: str, md_path: str):
        self.jsonl_path = jsonl_path
        self.md_path = md_path
        self._lock = threading.Lock()
        self.errors = []
        with open(self.jsonl_path, "w", encoding="utf-8") as f:
            f.write("")

    def log(self, step: str, method: str, path: str, actor: str, status_code, req_summary, resp_body: str):
        entry = {
            "timestamp": datetime.datetime.now(datetime.timezone.utc).isoformat(),
            "step": step,
            "method": method,
            "path": path,
            "actor": actor,
            "status_code": status_code,
            "request_summary": req_summary,
            "response_body": (resp_body or "")[:600],
        }
        with self._lock:
            self.errors.append(entry)
            with open(self.jsonl_path, "a", encoding="utf-8") as f:
                f.write(json.dumps(entry, ensure_ascii=False) + "\n")

    def write_markdown_report(self):
        grouped = defaultdict(list)
        for e in self.errors:
            msg = e["response_body"]
            try:
                parsed = json.loads(e["response_body"])
                msg = f"{parsed.get('code', '')}: {parsed.get('message', e['response_body'])}"
            except Exception:
                pass
            key = (e["step"], e["method"], e["path"], e["status_code"], msg[:140])
            grouped[key].append(e)

        with open(self.md_path, "w", encoding="utf-8") as f:
            f.write("# Báo cáo lỗi API khi sinh dữ liệu test\n\n")
            f.write(f"- Tổng số lượt lỗi ghi nhận: **{len(self.errors)}**\n")
            f.write(f"- Số nhóm lỗi duy nhất: **{len(grouped)}**\n\n")
            if not grouped:
                f.write("Không phát sinh lỗi API nào trong toàn bộ quá trình tạo dữ liệu.\n")
                return
            f.write("| STT | Bước | Method | Endpoint | HTTP | Số lần | Thông điệp / Chi tiết |\n")
            f.write("|---|---|---|---|---|---:|---|\n")
            for idx, (k, items) in enumerate(sorted(grouped.items(), key=lambda x: -len(x[1])), 1):
                step, method, path, code, msg = k
                safe_msg = msg.replace("|", "\\|").replace("\n", " ")
                f.write(f"| {idx} | {step} | `{method}` | `{path}` | {code} | {len(items)} | {safe_msg} |\n")
            f.write("\n## Chi tiết mẫu lỗi đầu tiên mỗi nhóm\n\n")
            for idx, (k, items) in enumerate(sorted(grouped.items(), key=lambda x: -len(x[1])), 1):
                sample = items[0]
                f.write(f"### {idx}. [{sample['step']}] `{sample['method']} {sample['path']}` (x{len(items)})\n")
                f.write(f"- Actor: `{sample['actor']}` | Status: `{sample['status_code']}`\n")
                f.write(f"- Request summary: `{json.dumps(sample['request_summary'], ensure_ascii=False)}`\n")
                f.write(f"- Response: `{sample['response_body']}`\n\n")


class ApiClient:
    def __init__(self, base_url: str, err_logger: ErrorLogger):
        self.base_url = base_url.rstrip("/")
        self.err_logger = err_logger
        self._tl = threading.local()

    def _session(self) -> requests.Session:
        if not hasattr(self._tl, "sess"):
            s = requests.Session()
            adapter = requests.adapters.HTTPAdapter(pool_connections=32, pool_maxsize=32)
            s.mount("http://", adapter)
            s.mount("https://", adapter)
            self._tl.sess = s
        return self._tl.sess

    def call(self, step: str, method: str, path: str, token: str = None, actor: str = "anon",
             json_body=None, params=None, files=None, data=None, req_summary=None):
        url = f"{self.base_url}{path}"
        headers = {}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        sess = self._session()
        try:
            resp = sess.request(
                method, url, headers=headers, json=json_body, params=params,
                files=files, data=data, timeout=30
            )
            if resp.status_code >= 400:
                summary = req_summary if req_summary is not None else (json_body if json_body is not None else data)
                self.err_logger.log(step, method, path, actor, resp.status_code, summary, resp.text)
                return None, resp.status_code
            if not resp.text or resp.status_code == 204:
                return {}, resp.status_code
            try:
                return resp.json(), resp.status_code
            except Exception:
                return {"raw": resp.text}, resp.status_code
        except Exception as exc:
            summary = req_summary if req_summary is not None else (json_body if json_body is not None else data)
            self.err_logger.log(step, method, path, actor, "EXC", summary, str(exc))
            return None, 0


def load_locations():
    with open(PROVINCES_JSON, encoding="utf-8") as f:
        provinces = json.load(f)
    with open(WARDS_JSON, encoding="utf-8") as f:
        wards = json.load(f)
    wards_by_prov = defaultdict(list)
    for w in wards:
        if w.get("lat") is not None and w.get("lng") is not None:
            wards_by_prov[w["provinceId"]].append(w)
    prov_map = {p["id"]: p for p in provinces}
    return prov_map, wards_by_prov


def load_image_pool():
    pool = []
    for folder in (ROOM_IMAGES_DIR, EXTRA_IMAGES_DIR):
        if os.path.isdir(folder):
            for fname in sorted(os.listdir(folder)):
                if fname.lower().endswith((".jpg", ".jpeg", ".png")):
                    pool.append(os.path.join(folder, fname))
    return pool


def main():
    parser = argparse.ArgumentParser(description="Seed Roomi database via REST APIs")
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--workers", type=int, default=8)
    args = parser.parse_args()

    t_start = time.time()
    rng = random.Random(20261223)
    err_logger = ErrorLogger(ERR_JSONL, ERR_MD)
    api = ApiClient(args.base_url, err_logger)
    stats = Counter()
    stats_lock = threading.Lock()

    def inc(key, n=1):
        with stats_lock:
            stats[key] += n

    prov_map, wards_by_prov = load_locations()
    hanoi_wards = wards_by_prov[1]
    # Prefer core Hanoi wards (urban + suburban) and also keep full Hanoi pool
    other_prov_ids = [79, 48, 31, 92, 24]
    image_pool = load_image_pool()
    rng.shuffle(image_pool)
    print(f"Loaded {len(hanoi_wards)} Hanoi wards, {len(image_pool)} images", flush=True)

    img_cursor = 0
    img_lock = threading.Lock()

    def next_image_path():
        nonlocal img_cursor
        with img_lock:
            p = image_pool[img_cursor % len(image_pool)]
            img_cursor += 1
            return p

    # =========================================================================
    # PHASE 1: Login Admin, 100 Landlords, 200 Tenants
    # =========================================================================
    print("Phase 1: Logging in 301 accounts...", flush=True)
    res, _ = api.call("phase1_login", "POST", "/api/v1/auth/login", actor="admin",
                      json_body={"username": "admin", "password": "123456"})
    if not res or not res.get("accessToken"):
        print("FATAL: Admin login failed!", flush=True)
        err_logger.write_markdown_report()
        return
    admin_token = res["accessToken"]

    landlords = []
    tenants = []

    def login_user(username, is_landlord, idx):
        r, _ = api.call("phase1_login", "POST", "/api/v1/auth/login", actor=username,
                        json_body={"username": username, "password": "123456"},
                        req_summary={"username": username})
        if r and r.get("accessToken"):
            u = r.get("user") or {}
            return {
                "idx": idx,
                "username": username,
                "userId": u.get("id"),
                "fullName": u.get("fullName", username),
                "gender": u.get("gender", "MALE"),
                "smokes": bool(u.get("smokes", False)),
                "hasPet": bool(u.get("hasPet", False)),
                "token": r["accessToken"],
                "is_hanoi": (idx <= 12 or (16 <= idx <= 83)) if is_landlord else (idx <= 160),
            }
        return None

    with ThreadPoolExecutor(max_workers=12) as ex:
        futs_l = [ex.submit(login_user, f"landlord_{i:03d}", True, i) for i in range(1, 101)]
        futs_t = [ex.submit(login_user, f"tenant_{i:03d}", False, i) for i in range(1, 201)]
        for f in futs_l:
            item = f.result()
            if item:
                landlords.append(item)
        for f in futs_t:
            item = f.result()
            if item:
                tenants.append(item)

    landlords.sort(key=lambda x: x["idx"])
    tenants.sort(key=lambda x: x["idx"])
    print(f"Logged in: {len(landlords)} landlords, {len(tenants)} tenants", flush=True)

    # =========================================================================
    # PHASE 1b: Upload 24 local avatar PNGs to /uploads/avatars & update profiles via API
    # =========================================================================
    print("Phase 1b: Uploading local avatars & updating 301 user profiles...", flush=True)
    avatar_palette = [
        (37, 99, 235), (79, 70, 229), (16, 185, 129), (245, 158, 11),
        (239, 68, 68), (168, 85, 247), (14, 165, 233), (236, 72, 153),
    ]
    local_avatar_urls = []
    for a_i in range(24):
        bg = avatar_palette[a_i % len(avatar_palette)]
        img = Image.new("RGB", (160, 160), bg)
        draw = ImageDraw.Draw(img)
        draw.ellipse((48, 28, 112, 92), fill=(255, 255, 255))
        draw.chord((26, 98, 134, 190), start=180, end=360, fill=(255, 255, 255))
        buf = io.BytesIO()
        img.save(buf, format="PNG")
        buf.seek(0)
        ur, _ = api.call(
            "phase1b_upload_avatar", "POST", "/api/v1/files/upload",
            token=admin_token, actor="admin",
            params={"folder": "avatars"},
            files=[("file", (f"avatar_{a_i+1}.png", buf, "image/png"))],
            req_summary={"folder": "avatars", "idx": a_i + 1}
        )
        if ur and ur.get("url"):
            local_avatar_urls.append(ur["url"])

    if local_avatar_urls:
        api.call("phase1b_update_profile", "PUT", "/api/v1/users/profile",
                 token=admin_token, actor="admin",
                 json_body={"avatarUrl": local_avatar_urls[0]},
                 req_summary={"user": "admin"})
        inc("avatars_updated")

        def set_user_avatar(u_obj):
            av_url = local_avatar_urls[u_obj["idx"] % len(local_avatar_urls)]
            pr, _ = api.call("phase1b_update_profile", "PUT", "/api/v1/users/profile",
                             token=u_obj["token"], actor=u_obj["username"],
                             json_body={"avatarUrl": av_url},
                             req_summary={"user": u_obj["username"]})
            if pr:
                inc("avatars_updated")

        with ThreadPoolExecutor(max_workers=args.workers) as ex:
            list(ex.map(set_user_avatar, landlords + tenants))
    print(f"Phase 1b done: avatars_uploaded={len(local_avatar_urls)}, profiles_updated={stats['avatars_updated']}", flush=True)

    # =========================================================================
    # PHASE 2: Landlord KYC Verifications (submit -> GET status -> Admin GET queue -> approve/reject)
    # =========================================================================
    print("Phase 2: Landlord verifications...", flush=True)
    doc_img = image_pool[0]

    def process_verification(ld):
        idx = ld["idx"]
        vtype = "OWNERSHIP_CERTIFICATE" if idx % 3 != 0 else "AUTHORIZATION_CONTRACT"
        area = "Hà Nội" if ld["is_hanoi"] else "TP. Hồ Chí Minh / Đà Nẵng"
        with open(doc_img, "rb") as fp:
            r, _ = api.call(
                "phase2_verify_submit", "POST", "/api/v1/landlord/verification/submit",
                token=ld["token"], actor=ld["username"],
                data={
                    "verificationType": vtype,
                    "propertyAddress": f"Số {10 + idx} Đường Xuân Thủy, {area}",
                    "documentNumber": f"GCN-{idx:04d}-2026",
                    "notes": "Hồ sơ xác minh quyền sở hữu hợp lệ.",
                },
                files=[("files", (f"doc_{idx}.jpg", fp, "image/jpeg"))],
                req_summary={"landlord": ld["username"], "type": vtype}
            )
        if not r or not r.get("id"):
            return
        inc("verifications_submitted")
        api.call("phase2_verify_status", "GET", "/api/v1/landlord/verification/status",
                 token=ld["token"], actor=ld["username"])

    with ThreadPoolExecutor(max_workers=8) as ex:
        list(ex.map(process_verification, landlords))

    # Admin fetches pending verifications queue via API before approving/rejecting
    ld_idx_by_uid = {ld["userId"]: ld["idx"] for ld in landlords if ld.get("userId")}
    ver_queue, _ = api.call("phase2_admin_list_verif", "GET", "/api/v1/admin/verifications",
                            token=admin_token, actor="admin", params={"status": "PENDING", "size": 200})
    for ver in (ver_queue or {}).get("items") or []:
        vid = ver.get("id")
        uid = (ver.get("landlord") or {}).get("id")
        idx = ld_idx_by_uid.get(uid, 999)
        if idx >= 16:
            ar, _ = api.call("phase2_verify_approve", "POST", f"/api/v1/admin/verifications/{vid}/approve",
                             token=admin_token, actor="admin", req_summary={"verificationId": vid})
            if ar:
                inc("verifications_approved")
        elif idx <= 8:
            rr, _ = api.call("phase2_verify_reject", "POST", f"/api/v1/admin/verifications/{vid}/reject",
                             token=admin_token, actor="admin",
                             json_body={"reason": "Ảnh chụp giấy tờ chưa rõ dấu giáp lai, vui lòng bổ sung."})
            if rr:
                inc("verifications_rejected")

    # Fetch public amenities list from API
    amenities_resp, _ = api.call("phase3_get_amenities", "GET", "/api/v1/public/amenities", actor="anon")
    amenities_from_api = [a["name"] for a in amenities_resp if isinstance(a, dict) and a.get("name")] if isinstance(amenities_resp, list) else []
    amenities_pool = amenities_from_api or AMENITIES_POOL

    # =========================================================================
    # PHASE 3 & 4: Buildings, Utility Services, Room Images, 1,000 Rooms & Moderation
    # =========================================================================
    print("Phase 3-4: Creating ~250 buildings, ~500 services, uploading room images & creating 1,000 rooms...", flush=True)

    # Assign 80% Hanoi vs 20% other provinces deterministically by landlord idx
    other_cnt = 0
    for ld in landlords:
        if ld["is_hanoi"]:
            ld["provinceId"] = 1
            ld["ward"] = rng.choice(hanoi_wards)
        else:
            pid = other_prov_ids[other_cnt % len(other_prov_ids)]
            other_cnt += 1
            ld["provinceId"] = pid
            ld["ward"] = rng.choice(wards_by_prov[pid])

    def setup_landlord_assets(ld):
        idx = ld["idx"]
        pid = ld["provinceId"]
        ward = ld["ward"]
        prov_name = prov_map[pid]["name"]
        streets = STREET_NAMES_HN if pid == 1 else STREET_NAMES_OTHER

        # 3a. Create 2-3 buildings
        num_buildings = 3 if idx % 2 == 1 else 2
        ld["buildings"] = []
        for b_idx in range(1, num_buildings + 1):
            b_ward = rng.choice(hanoi_wards if pid == 1 else wards_by_prov[pid])
            b_lat = round(b_ward["lat"] + rng.uniform(-0.005, 0.005), 6)
            b_lng = round(b_ward["lng"] + rng.uniform(-0.005, 0.005), 6)
            street = rng.choice(streets)
            addr = f"Số {rng.randint(1, 250)} {street}, {b_ward['name']}, {prov_name}"
            br, _ = api.call(
                "phase3_building", "POST", "/api/v1/landlord/buildings",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "name": f"Nhà trọ {ld['fullName'].split()[-1]} {idx:03d}-{b_idx}",
                    "provinceId": pid,
                    "wardId": b_ward["id"],
                    "addressDetail": addr,
                    "numFloors": rng.randint(4, 7),
                    "generalRules": "Giờ giấc tự do, giữ vệ sinh chung, không gây ồn sau 23h.",
                    "latitude": b_lat,
                    "longitude": b_lng,
                },
            )
            if br and br.get("id"):
                ld["buildings"].append(br)
                inc("buildings")

        # 3b. Create 5 utility services covering all 4 BillingMethod types
        svc_defs = [
            ("Tiền điện sinh hoạt", "ELECTRICITY", "kWh", rng.choice([3500, 3800, 4000]), "METER_INDEX"),
            ("Tiền nước sinh hoạt", "WATER", "m3", rng.choice([22000, 25000, 28000]), "METER_INDEX"),
            ("Internet Wi-Fi", "INTERNET", "phòng/tháng", 100000, "FIXED_PER_ROOM"),
            ("Vệ sinh & rác thải", "CLEANING", "người/tháng", 50000, "FIXED_PER_PERSON"),
            ("Gửi xe máy", "PARKING", "xe/tháng", 120000, "FIXED_PER_UNIT"),
        ]
        ld["services"] = []
        for s_name, s_cat, s_unit, s_price, s_method in svc_defs:
            sr, _ = api.call(
                "phase3_service", "POST", "/api/v1/landlord/services",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "name": s_name,
                    "category": s_cat,
                    "unit": s_unit,
                    "unitPrice": s_price,
                    "billingMethod": s_method,
                },
            )
            if sr and sr.get("id"):
                ld["services"].append(sr)
                inc("services")

        # 3c. Exercise GET detail -> PUT edit & DELETE flows for buildings & services (following real UI flows)
        if idx <= 25 and ld["buildings"]:
            b_edit_id = ld["buildings"][0]["id"]
            b_det, _ = api.call("phase3_get_building", "GET", f"/api/v1/landlord/buildings/{b_edit_id}",
                                token=ld["token"], actor=ld["username"])
            if b_det and b_det.get("id"):
                ub, _ = api.call(
                    "phase3_update_building", "PUT", f"/api/v1/landlord/buildings/{b_edit_id}",
                    token=ld["token"], actor=ld["username"],
                    json_body={
                        "name": b_det["name"],
                        "provinceId": b_det["provinceId"],
                        "wardId": b_det["wardId"],
                        "addressDetail": b_det["addressDetail"],
                        "numFloors": b_det["numFloors"],
                        "generalRules": f"{b_det.get('generalRules') or ''} Có camera an ninh 24/7.".strip(),
                        "latitude": b_det["latitude"],
                        "longitude": b_det["longitude"],
                    },
                )
                if ub:
                    inc("buildings_updated")
            tmp_b, _ = api.call(
                "phase3_create_tmp_building", "POST", "/api/v1/landlord/buildings",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "name": f"Tòa nháp xóa #{idx}",
                    "provinceId": pid,
                    "wardId": ward["id"],
                    "addressDetail": f"Số 1 Đường Nháp, {ward['name']}, {prov_name}",
                    "numFloors": 3,
                },
            )
            if tmp_b and tmp_b.get("id"):
                _, dsc = api.call("phase3_delete_building", "DELETE", f"/api/v1/landlord/buildings/{tmp_b['id']}",
                                  token=ld["token"], actor=ld["username"])
                if dsc == 200:
                    inc("buildings_deleted")

        if idx <= 25 and ld["services"]:
            s_edit_id = ld["services"][-1]["id"]
            s_det, _ = api.call("phase3_get_service", "GET", f"/api/v1/landlord/services/{s_edit_id}",
                                token=ld["token"], actor=ld["username"])
            if s_det and s_det.get("id"):
                us, _ = api.call(
                    "phase3_update_service", "PUT", f"/api/v1/landlord/services/{s_edit_id}",
                    token=ld["token"], actor=ld["username"],
                    json_body={
                        "name": s_det["name"],
                        "category": s_det["category"],
                        "unit": s_det["unit"],
                        "unitPrice": s_det["unitPrice"] + 10000,
                        "billingMethod": s_det["billingMethod"],
                    },
                )
                if us:
                    inc("services_updated")
            tmp_s, _ = api.call(
                "phase3_create_tmp_service", "POST", "/api/v1/landlord/services",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "name": "Dịch vụ tạm xóa",
                    "category": "OTHER",
                    "unit": "lần",
                    "unitPrice": 20000,
                    "billingMethod": "FIXED_PER_UNIT",
                },
            )
            if tmp_s and tmp_s.get("id"):
                _, dsc = api.call("phase3_delete_service", "DELETE", f"/api/v1/landlord/services/{tmp_s['id']}",
                                  token=ld["token"], actor=ld["username"])
                if dsc == 200:
                    inc("services_deleted")

        # 4a. Query buildings & services via API (just like RoomFormModal does before creating rooms)
        b_list_resp, _ = api.call("phase4_list_buildings", "GET", "/api/v1/landlord/buildings",
                                  token=ld["token"], actor=ld["username"], params={"page": 0, "size": 50})
        api_buildings = (b_list_resp or {}).get("items") or ld["buildings"]
        s_list_resp, _ = api.call("phase4_list_services", "GET", "/api/v1/landlord/services",
                                  token=ld["token"], actor=ld["username"])
        api_services = s_list_resp if isinstance(s_list_resp, list) else ld["services"]

        # 4b. Create 10 rooms per landlord => 1,000 rooms total, each room gets its own unique local images
        ld["rooms"] = []
        service_ids = [s["id"] for s in api_services]
        for r_idx in range(1, 11):
            use_building = len(api_buildings) > 0 and r_idx <= 8
            b = api_buildings[(r_idx - 1) % len(api_buildings)] if use_building else None
            r_ward = ward if not b else {"id": b["wardId"], "lat": b["latitude"], "lng": b["longitude"], "name": ""}
            r_lat = round((b["latitude"] if b else ward["lat"]) + rng.uniform(-0.002, 0.002), 6)
            r_lng = round((b["longitude"] if b else ward["lng"]) + rng.uniform(-0.002, 0.002), 6)

            is_borderline = (r_idx == 10 and 16 <= idx <= 95)  # 80 PENDING_REVIEW rooms in clean landlord range
            is_private = (r_idx == 9 and idx > 60)      # 40 private rooms
            target_img_count = 1 if is_private else 3

            uploaded_imgs = []
            attempts = 0
            while len(uploaded_imgs) < target_img_count and attempts < 8:
                attempts += 1
                need = target_img_count - len(uploaded_imgs)
                batch_paths = [next_image_path() for _ in range(need)]
                opened = []
                try:
                    files_payload = []
                    for p in batch_paths:
                        fp = open(p, "rb")
                        opened.append(fp)
                        files_payload.append(("files", (os.path.basename(p), fp, "image/jpeg")))
                    ur, _ = api.call(
                        "phase4_upload_images", "POST", "/api/v1/landlord/rooms/upload-images",
                        token=ld["token"], actor=ld["username"], files=files_payload,
                        req_summary={"landlord": ld["username"], "room_idx": r_idx, "count": need}
                    )
                    if isinstance(ur, list):
                        for item in ur:
                            if not item.get("duplicateWithOtherLandlord"):
                                uploaded_imgs.append(item)
                                inc("room_images_uploaded")
                            else:
                                inc("upload_duplicate_skipped")
                finally:
                    for fp in opened:
                        fp.close()

            img_urls = [u["watermarkedUrl"] for u in uploaded_imgs]
            img_hashes = [u.get("imageHash") or "" for u in uploaded_imgs]

            listed_price = 450000 if is_borderline else rng.choice([2500000, 3200000, 3800000, 4500000, 5200000, 6000000, 7200000])
            deposit = 0 if is_borderline else listed_price
            area = round(rng.uniform(18.0, 42.0), 1)
            amenities = rng.sample(amenities_pool, k=rng.randint(4, 9))
            street = rng.choice(streets)
            addr_detail = b["addressDetail"] if b else f"Số {rng.randint(1, 200)} {street}, {ward['name']}, {prov_name}"
            room_name = f"Phòng {100 + r_idx}" if b else f"Nhà trọ độc lập #{idx}-{r_idx}"

            payload = {
                "buildingId": b["id"] if b else None,
                "provinceId": b["provinceId"] if b else pid,
                "wardId": r_ward["id"],
                "addressDetail": addr_detail,
                "name": room_name,
                "floor": rng.randint(1, 5),
                "area": area,
                "listedPrice": listed_price,
                "standardDeposit": deposit,
                "maxCapacity": rng.choice([2, 3, 4]),
                "furnishingLevel": rng.choice(["EMPTY", "BASIC", "FULL"]),
                "amenities": amenities,
                "serviceIds": service_ids,
                "description": (
                    f"{room_name} thoáng mát, sạch sẽ, an ninh đảm bảo tại {prov_name}. "
                    f"Phù hợp sinh viên và người đi làm."
                ),
                "coverImageUrl": img_urls[0] if img_urls else None,
                "imageUrls": img_urls if not is_private else img_urls[:1],
                "imageHashes": img_hashes if not is_private else img_hashes[:1],
                "latitude": r_lat,
                "longitude": r_lng,
                "isPublic": not is_private,
            }
            rr, _ = api.call(
                "phase4_create_room", "POST", "/api/v1/landlord/rooms",
                token=ld["token"], actor=ld["username"], json_body=payload,
                req_summary={"landlord": ld["username"], "room": room_name, "borderline": is_borderline}
            )
            if rr and rr.get("id"):
                inc("rooms_created")
                # Follow real Edit Room flow (GET detail -> fill -> PUT update) on first room for sample landlords
                if r_idx == 1 and idx <= 30:
                    r_det, _ = api.call("phase4_get_room", "GET", f"/api/v1/landlord/rooms/{rr['id']}",
                                        token=ld["token"], actor=ld["username"])
                    if r_det and r_det.get("id"):
                        upd_payload = {
                            "buildingId": r_det.get("buildingId"),
                            "provinceId": r_det.get("provinceId"),
                            "wardId": r_det.get("wardId"),
                            "addressDetail": r_det.get("addressDetail"),
                            "name": r_det["name"],
                            "floor": r_det["floor"],
                            "area": r_det["area"],
                            "listedPrice": r_det["listedPrice"] + 100000,
                            "standardDeposit": r_det["standardDeposit"],
                            "maxCapacity": r_det["maxCapacity"],
                            "furnishingLevel": r_det.get("furnishingLevel", "BASIC"),
                            "amenities": r_det.get("amenities", amenities),
                            "serviceIds": r_det.get("serviceIds", service_ids),
                            "description": f"{r_det.get('description', '')} Đã cập nhật đầy đủ nội thất.".strip(),
                            "status": r_det.get("status", "AVAILABLE"),
                            "coverImageUrl": r_det.get("coverImageUrl"),
                            "imageUrls": r_det.get("imageUrls", img_urls),
                            "imageHashes": img_hashes,
                            "latitude": r_det.get("latitude"),
                            "longitude": r_det.get("longitude"),
                            "isPublic": r_det.get("isPublic", True),
                        }
                        ur_room, _ = api.call("phase4_update_room", "PUT", f"/api/v1/landlord/rooms/{rr['id']}",
                                              token=ld["token"], actor=ld["username"], json_body=upd_payload)
                        if ur_room and ur_room.get("id"):
                            rr = ur_room
                            inc("rooms_updated")
                elif not is_private and not is_borderline and r_idx == 8 and idx <= 25:
                    # Exercise /post endpoint
                    pr, _ = api.call("phase4_room_post", "POST", f"/api/v1/landlord/rooms/{rr['id']}/post",
                                     token=ld["token"], actor=ld["username"], req_summary={"roomId": rr["id"]})
                    if pr:
                        rr = pr
                        inc("rooms_posted")
                ld["rooms"].append(rr)

        # Exercise DELETE room flow on a temporary unpublished room for first 20 landlords
        if idx <= 20:
            tmp_r, _ = api.call(
                "phase4_create_tmp_room", "POST", "/api/v1/landlord/rooms",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "provinceId": pid,
                    "wardId": ward["id"],
                    "addressDetail": f"Số 99 Đường Nháp, {ward['name']}",
                    "name": f"Phòng nháp xóa #{idx}",
                    "floor": 1,
                    "area": 20.0,
                    "listedPrice": 2000000,
                    "standardDeposit": 2000000,
                    "maxCapacity": 2,
                    "isPublic": False,
                },
            )
            if tmp_r and tmp_r.get("id"):
                _, dr_sc = api.call("phase4_delete_room", "DELETE", f"/api/v1/landlord/rooms/{tmp_r['id']}",
                                    token=ld["token"], actor=ld["username"])
                if dr_sc == 200:
                    inc("rooms_deleted")

    # Create rooms for reported/unverified landlords (landlord_001..015) FIRST so they get lowest IDs (bottom of list)
    with ThreadPoolExecutor(max_workers=args.workers) as ex:
        list(ex.map(setup_landlord_assets, landlords[:15]))
    with ThreadPoolExecutor(max_workers=args.workers) as ex:
        list(ex.map(setup_landlord_assets, landlords[15:]))

    # Admin Moderation Queue flow: GET /moderation -> GET /{id}/moderation-detail -> approve/reject
    print("Phase 4b: Admin reviewing pending rooms via moderation API...", flush=True)
    pending_mod_rooms, _ = api.call("phase4_admin_list_mod", "GET", "/api/v1/admin/rooms/moderation",
                                    token=admin_token, actor="admin", params={"moderationStatus": "PENDING_REVIEW"})
    room_by_id = {r["id"]: (ld, r) for ld in landlords for r in ld.get("rooms", []) if r.get("id")}
    if isinstance(pending_mod_rooms, list):
        for mod_idx, mr in enumerate(pending_mod_rooms):
            rid = mr.get("id")
            if not rid:
                continue
            api.call("phase4_admin_mod_detail", "GET", f"/api/v1/admin/rooms/{rid}/moderation-detail",
                     token=admin_token, actor="admin", req_summary={"roomId": rid})
            owner_pair = room_by_id.get(rid)
            ld_idx = owner_pair[0]["idx"] if owner_pair else (mod_idx + 1)
            if ld_idx <= 65:
                ar, _ = api.call("phase4_room_approve", "POST", f"/api/v1/admin/rooms/{rid}/approve",
                                 token=admin_token, actor="admin", req_summary={"roomId": rid})
                if ar and owner_pair:
                    owner_pair[1].update(ar)
                    inc("rooms_approved")
            else:
                rj, _ = api.call("phase4_room_reject", "POST", f"/api/v1/admin/rooms/{rid}/reject",
                                 token=admin_token, actor="admin",
                                 json_body={"reason": "Giá niêm yết thấp bất thường và thiếu tiền cọc tiêu chuẩn."})
                if rj and owner_pair:
                    owner_pair[1].update(rj)
                    inc("rooms_rejected")

    available_rooms_total = sum(
        1 for ld in landlords for r in ld.get("rooms", []) if r.get("status") == "AVAILABLE"
    )
    print(f"Phase 3-4 done: buildings={stats['buildings']}, services={stats['services']}, rooms={stats['rooms_created']} (AVAILABLE={available_rooms_total})", flush=True)

    # =========================================================================
    # PHASE 5: Tenant Profiles & Link Invitations (each landlord creates 8 profiles & links to 200 tenants)
    # =========================================================================
    print("Phase 5: Creating landlord tenant profiles and linking tenant user accounts...", flush=True)
    tenant_user_locks = {t["userId"]: threading.Lock() for t in tenants if t.get("userId")}
    active_tenant_users = [t for t in tenants if t.get("userId")]

    def setup_landlord_tenants(ld):
        idx = ld["idx"]
        ld["tenant_profiles"] = []
        for k in range(8):
            tu = active_tenant_users[(idx * 7 + k * 13) % len(active_tenant_users)]
            cccd = f"001099{idx:03d}{k:03d}"
            phone = f"097{idx:03d}{k:04d}"
            tr, _ = api.call(
                "phase5_create_tenant", "POST", "/api/v1/landlord/tenants",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "fullName": tu["fullName"],
                    "phone": phone,
                    "idCardNumber": cccd,
                    "gender": tu["gender"],
                    "dateOfBirth": f"{rng.randint(1996, 2005):04d}-{rng.randint(1, 12):02d}-{rng.randint(1, 28):02d}",
                    "hometown": "Hà Nội" if idx <= 80 else "TP. Hồ Chí Minh",
                },
                req_summary={"landlord": ld["username"], "cccd": cccd}
            )
            if not tr or not tr.get("id"):
                continue
            inc("tenant_profiles")
            tid = tr["id"]
            if k == 0 and idx <= 30:
                t_det, _ = api.call("phase5_get_tenant", "GET", f"/api/v1/landlord/tenants/{tid}",
                                    token=ld["token"], actor=ld["username"])
                if t_det and t_det.get("id"):
                    ut, _ = api.call(
                        "phase5_update_tenant", "PUT", f"/api/v1/landlord/tenants/{tid}",
                        token=ld["token"], actor=ld["username"],
                        json_body={
                            "fullName": t_det["fullName"],
                            "phone": t_det["phone"],
                            "idCardNumber": t_det["idCardNumber"],
                            "gender": t_det.get("gender"),
                            "dateOfBirth": t_det.get("dateOfBirth"),
                            "hometown": "Quận Cầu Giấy, Hà Nội" if idx <= 80 else "TP. Hồ Chí Minh",
                        },
                    )
                    if ut:
                        tr = ut
                        inc("tenants_updated")

            # Search linkable user from API before inviting (same flow as TenantFormModal)
            target_uid = tu["userId"]
            if k < 3:
                lu, _ = api.call("phase5_search_linkable", "GET", "/api/v1/landlord/tenants/linkable-users",
                                 token=ld["token"], actor=ld["username"],
                                 params={"keyword": tu["username"], "page": 0, "size": 5})
                lu_items = (lu or {}).get("items") or []
                if lu_items:
                    target_uid = lu_items[0].get("id", target_uid)

            # Link sequentially under per-tenant-user lock so pending invite never collides
            with tenant_user_locks[tu["userId"]]:
                _, sc = api.call(
                    "phase5_invite_link", "POST", f"/api/v1/landlord/tenants/{tid}/invite-link",
                    token=ld["token"], actor=ld["username"],
                    json_body={"userId": target_uid},
                    req_summary={"tenantId": tid, "userId": target_uid}
                )
                if sc == 200:
                    inc("invitations_sent")
                    if k == 7 and idx <= 15:
                        # Cancel some invitations to exercise cancel-invitation
                        _, csc = api.call(
                            "phase5_cancel_invite", "DELETE", f"/api/v1/landlord/tenants/{tid}/cancel-invitation",
                            token=ld["token"], actor=ld["username"], req_summary={"tenantId": tid}
                        )
                        if csc == 200:
                            inc("invitations_cancelled")
                    else:
                        pend, _ = api.call(
                            "phase5_get_pending_invite", "GET", "/api/v1/tenant/link-invitations/pending",
                            token=tu["token"], actor=tu["username"], req_summary={"userId": tu["userId"]}
                        )
                        inv_id = (pend or {}).get("invitation", {}).get("id") if pend else None
                        if inv_id:
                            if k == 6 and idx <= 20:
                                _, rsc = api.call(
                                    "phase5_reject_invite", "POST", f"/api/v1/tenant/link-invitations/{inv_id}/reject",
                                    token=tu["token"], actor=tu["username"],
                                    json_body={"reason": "Nhầm thông tin phòng thuê."},
                                    req_summary={"invitationId": inv_id}
                                )
                                if rsc == 200:
                                    inc("invitations_rejected")
                            else:
                                _, asc = api.call(
                                    "phase5_accept_invite", "POST", f"/api/v1/tenant/link-invitations/{inv_id}/accept",
                                    token=tu["token"], actor=tu["username"], req_summary={"invitationId": inv_id}
                                )
                                if asc == 200:
                                    inc("invitations_accepted")
                                    tr["linked_user"] = tu
            ld["tenant_profiles"].append(tr)

        if idx <= 20:
            tmp_t, _ = api.call(
                "phase5_create_tmp_tenant", "POST", "/api/v1/landlord/tenants",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "fullName": f"Khách nháp xóa #{idx}",
                    "phone": f"0999{idx:06d}",
                    "idCardNumber": f"001999{idx:06d}",
                    "gender": "MALE",
                },
            )
            if tmp_t and tmp_t.get("id"):
                _, dt_sc = api.call("phase5_delete_tenant", "DELETE", f"/api/v1/landlord/tenants/{tmp_t['id']}",
                                    token=ld["token"], actor=ld["username"])
                if dt_sc == 200:
                    inc("tenants_deleted")

    with ThreadPoolExecutor(max_workers=args.workers) as ex:
        list(ex.map(setup_landlord_tenants, landlords))

    print(f"Phase 5 done: profiles={stats['tenant_profiles']}, accepted={stats['invitations_accepted']}, rejected={stats['invitations_rejected']}", flush=True)

    # =========================================================================
    # PHASE 6: ~5,000 Contracts & ~15,000 Invoices (all reachable statuses)
    # =========================================================================
    print("Phase 6: Generating ~5,000 contracts and ~15,000 invoices via API...", flush=True)
    today = datetime.date.today()
    future_due = (today + datetime.timedelta(days=10)).isoformat()
    past_due = (today - datetime.timedelta(days=5)).isoformat()

    active_contracts_for_extras = []
    extras_lock = threading.Lock()

    def build_svc_items(contract_resp, meter_state, include_meter=True):
        items = []
        for cs in contract_resp.get("services") or []:
            csid = cs["id"]
            bm = cs.get("billingMethod")
            if bm == "METER_INDEX":
                if not include_meter:
                    items.append({"contractServiceId": csid})
                else:
                    prev = meter_state.get(csid, cs.get("lastIndex") or 0)
                    step = rng.randint(45, 160) if "điện" in (cs.get("serviceName") or "").lower() else rng.randint(4, 14)
                    new_idx = prev + step
                    items.append({"contractServiceId": csid, "currentIndex": new_idx})
            elif bm == "FIXED_PER_PERSON":
                items.append({"contractServiceId": csid, "quantity": 1})
            elif bm == "FIXED_PER_UNIT":
                items.append({"contractServiceId": csid, "quantity": 1})
            else:
                items.append({"contractServiceId": csid, "quantity": 1})
        return items

    def commit_meter(contract_resp, items_sent, meter_state):
        for it in items_sent:
            if "currentIndex" in it and it["currentIndex"] is not None:
                meter_state[it["contractServiceId"]] = it["currentIndex"]

    def make_invoice(ld, contract_resp, period, meter_state, target_status="PAID", linked_tenant=None):
        cid = contract_resp["id"]
        is_draft = target_status in ("DRAFT", "DRAFT_PUBLISH", "DRAFT_PAST_PUBLISH")
        items = build_svc_items(contract_resp, meter_state, include_meter=(target_status != "DRAFT"))
        due = past_due if target_status == "DRAFT_PAST_PUBLISH" else future_due
        inv_payload = {
            "contractId": cid,
            "billingPeriod": period,
            "dueDate": due,
            "isDraft": is_draft,
            "note": f"Hóa đơn tiền phòng kỳ {period}",
            "items": items,
        }
        inv, _ = api.call(
            "phase6_create_invoice", "POST", "/api/v1/landlord/invoices",
            token=ld["token"], actor=ld["username"], json_body=inv_payload,
            req_summary={"contractId": cid, "period": period, "target": target_status}
        )
        if not inv or not inv.get("id"):
            return None
        inc("invoices_created")
        iid = inv["id"]

        if target_status == "DRAFT":
            inc("inv_DRAFT")
            return inv

        commit_meter(contract_resp, items, meter_state)

        if target_status == "EDIT_THEN_UNPAID":
            # Flow: GET invoice detail -> modify items/note/dueDate -> PUT update
            inv_det, _ = api.call("phase6_get_invoice", "GET", f"/api/v1/landlord/invoices/{iid}",
                                  token=ld["token"], actor=ld["username"])
            if inv_det and inv_det.get("id"):
                upd_items = []
                for it in inv_det.get("items") or []:
                    if it.get("contractServiceId"):
                        upd_item = {"contractServiceId": it["contractServiceId"]}
                        if it.get("currentIndex") is not None:
                            upd_item["currentIndex"] = it["currentIndex"]
                        elif it.get("quantity") is not None:
                            upd_item["quantity"] = it["quantity"]
                        upd_items.append(upd_item)
                ui, _ = api.call(
                    "phase6_update_invoice", "PUT", f"/api/v1/landlord/invoices/{iid}",
                    token=ld["token"], actor=ld["username"],
                    json_body={
                        "dueDate": future_due,
                        "note": f"Đã rà soát lại số liệu hóa đơn kỳ {period}",
                        "items": upd_items,
                    },
                )
                if ui and ui.get("id"):
                    inv = ui
                    inc("inv_UPDATED")
            inc("inv_UNPAID")
            return inv

        if target_status in ("DRAFT_PUBLISH", "DRAFT_PAST_PUBLISH"):
            pub, _ = api.call(
                "phase6_publish_invoice", "PUT", f"/api/v1/landlord/invoices/{iid}/publish",
                token=ld["token"], actor=ld["username"], req_summary={"invoiceId": iid}
            )
            if pub and pub.get("id"):
                inv = pub
                inc("inv_PUBLISHED")
            if target_status == "DRAFT_PAST_PUBLISH":
                inc("inv_UNPAID_PAST_DUE")
            else:
                inc("inv_UNPAID")
            return inv

        if target_status == "CANCELLED":
            can, _ = api.call(
                "phase6_cancel_invoice", "POST", f"/api/v1/landlord/invoices/{iid}/cancel",
                token=ld["token"], actor=ld["username"],
                json_body={"cancelReason": "Nhập nhầm chỉ số công tơ, lập lại kỳ cước."},
                req_summary={"invoiceId": iid}
            )
            if can:
                inc("inv_CANCELLED")
            return can

        if target_status == "PAID":
            pay, _ = api.call(
                "phase6_pay_invoice", "POST", f"/api/v1/landlord/invoices/{iid}/payment",
                token=ld["token"], actor=ld["username"],
                json_body={"paymentAmount": inv["totalAmount"], "paymentNote": "Đã nhận chuyển khoản đầy đủ"},
                req_summary={"invoiceId": iid, "amount": inv["totalAmount"]}
            )
            if pay:
                inc("inv_PAID")
            return pay

        if target_status == "PARTIALLY_PAID":
            half = max(500000, int(inv["totalAmount"] // 2))
            pay, _ = api.call(
                "phase6_partial_pay", "POST", f"/api/v1/landlord/invoices/{iid}/payment",
                token=ld["token"], actor=ld["username"],
                json_body={"paymentAmount": half, "paymentNote": "Khách thanh toán trước 50%"},
                req_summary={"invoiceId": iid, "amount": half}
            )
            if pay:
                inc("inv_PARTIALLY_PAID")
            return pay

        if target_status == "UNPAID_TRANSFER" and linked_tenant is not None:
            api.call(
                "phase6_confirm_transferred", "POST", f"/api/v1/tenant/invoices/{iid}/confirm-transferred",
                token=linked_tenant["token"], actor=linked_tenant["username"],
                req_summary={"invoiceId": iid}
            )
            inc("inv_TRANSFER_NOTIFIED")

        inc("inv_UNPAID")
        return inv

    def terminate_contract(ld, contract_resp, meter_state, refund_mode="AUTO"):
        cid = contract_resp["id"]
        already_refunded = (refund_mode == "REFUND")
        # Real UI flow: call GET termination-preview before POST terminate
        preview, _ = api.call(
            "phase6_term_preview", "GET", f"/api/v1/landlord/contracts/{cid}/termination-preview",
            token=ld["token"], actor=ld["username"], req_summary={"contractId": cid}
        )
        src_for_items = {"services": (preview or {}).get("services") or contract_resp.get("services") or []}
        items = build_svc_items(src_for_items, meter_state, include_meter=True)
        term_payload = {
            "items": items,
            "adjustments": [],
            "alreadyRefunded": already_refunded,
            "note": "Thanh lý hợp đồng kết thúc kỳ thuê.",
        }
        term_inv, _ = api.call(
            "phase6_terminate_contract", "POST", f"/api/v1/landlord/contracts/{cid}/terminate",
            token=ld["token"], actor=ld["username"], json_body=term_payload,
            req_summary={"contractId": cid, "alreadyRefunded": already_refunded}
        )
        if not term_inv or not term_inv.get("id"):
            return None
        inc("contracts_terminated")
        inc("invoices_created")
        st = term_inv.get("status")
        if st == "PENDING_REFUND":
            if refund_mode == "CONFIRM_REFUND":
                cf, _ = api.call(
                    "phase6_confirm_refund", "POST", f"/api/v1/landlord/invoices/{term_inv['id']}/confirm-refund",
                    token=ld["token"], actor=ld["username"],
                    json_body={"paymentNote": "Đã chuyển khoản hoàn cọc cho khách."},
                    req_summary={"invoiceId": term_inv["id"]}
                )
                if cf:
                    inc("inv_REFUND")
            else:
                inc("inv_PENDING_REFUND")
        elif st == "REFUND":
            inc("inv_REFUND")
        elif st == "PAID":
            inc("inv_PAID")
        else:
            inc(f"inv_{st}")
        return term_inv

    def run_room_contracts(ld, room, r_global_idx):
        if room.get("status") != "AVAILABLE" or not ld.get("tenant_profiles"):
            return
        # Query real API lists just like ContractFormModal does
        avail_resp, _ = api.call("phase6_list_avail_rooms", "GET", "/api/v1/landlord/rooms",
                                 token=ld["token"], actor=ld["username"],
                                 params={"status": "AVAILABLE", "page": 0, "size": 50})
        avail_items = (avail_resp or {}).get("items") or []
        picked_room = next((r for r in avail_items if r.get("id") == room["id"]), room)

        tenants_resp, _ = api.call("phase6_list_tenants", "GET", "/api/v1/landlord/tenants",
                                   token=ld["token"], actor=ld["username"], params={"page": 0, "size": 50})
        t_profiles = (tenants_resp or {}).get("items") or ld["tenant_profiles"]
        linked_by_id = {tp["id"]: tp.get("linked_user") for tp in ld["tenant_profiles"]}

        svcs_resp, _ = api.call("phase6_list_services", "GET", "/api/v1/landlord/services",
                                token=ld["token"], actor=ld["username"])
        svcs_list = svcs_resp if isinstance(svcs_resp, list) and svcs_resp else ld["services"]
        svc_req = [
            {"serviceId": s["id"], "initialIndex": 0, "appliedUnitPrice": s["unitPrice"]}
            for s in svcs_list
        ]
        price = int(picked_room.get("listedPrice") or 3500000)
        if price < 1000000:
            price = 3200000
        deposit = price

        def pick_tenant(k):
            tp = t_profiles[(r_global_idx + k) % len(t_profiles)]
            return tp, linked_by_id.get(tp["id"])

        def create_one(start_d, end_d, k):
            rep, linked = pick_tenant(k)
            c, _ = api.call(
                "phase6_create_contract", "POST", "/api/v1/landlord/contracts",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "roomId": picked_room["id"],
                    "representativeTenantId": rep["id"],
                    "tenantIds": [rep["id"]],
                    "startDate": start_d,
                    "endDate": end_d,
                    "rentPrice": price,
                    "depositAmount": deposit,
                    "paymentCycleDay": 5,
                    "termsAndConditions": "Thanh toán đúng hạn ngày 05 hàng tháng.",
                    "services": svc_req,
                },
                req_summary={"roomId": picked_room["id"], "start": start_d}
            )
            if c and c.get("id"):
                inc("contracts_created")
            return c, rep, linked

        # Cycle 0 (03/2026 -> 03/2026): extra on first 300 rooms so total contracts ~5,000
        if r_global_idx < 300:
            c0, _, _ = create_one("2026-03-01", "2026-03-31", 0)
            if c0:
                ms = {}
                make_invoice(ld, c0, "03/2026", ms, "PAID")
                terminate_contract(ld, c0, ms, refund_mode="REFUND")

        # Cycle 1: 2026-04 .. 2026-06
        c1, _, _ = create_one("2026-04-01", "2026-06-30", 1)
        if c1:
            ms = {}
            for p in ("04/2026", "05/2026", "06/2026"):
                make_invoice(ld, c1, p, ms, "PAID")
            rmode = "PENDING_REFUND" if r_global_idx % 5 == 0 else ("CONFIRM_REFUND" if r_global_idx % 2 == 0 else "REFUND")
            terminate_contract(ld, c1, ms, refund_mode=rmode)

        # Cycle 2 + 3 (amend -> SUPERSEDED + v2): 2026-06 .. 2026-09
        c2, _, _ = create_one("2026-06-01", "2026-09-30", 2)
        if c2:
            ms2 = {}
            make_invoice(ld, c2, "06/2026", ms2, "PAID")
            make_invoice(ld, c2, "07/2026", ms2, "CANCELLED")
            # Real UI Amend flow: GET /contracts/{id} to read old contract details & services before amending
            c2_det, _ = api.call("phase6_get_contract", "GET", f"/api/v1/landlord/contracts/{c2['id']}",
                                 token=ld["token"], actor=ld["username"])
            src_svcs = (c2_det or c2).get("services") or []
            amend_svc = [
                {
                    "serviceId": cs["serviceId"],
                    "initialIndex": ms2.get(cs["id"], cs.get("lastIndex") or 0) if cs.get("billingMethod") == "METER_INDEX" else 0,
                    "appliedUnitPrice": cs["appliedUnitPrice"],
                }
                for cs in src_svcs if cs.get("serviceId")
            ]
            c3, _ = api.call(
                "phase6_amend_contract", "POST", f"/api/v1/landlord/contracts/{c2['id']}/amend",
                token=ld["token"], actor=ld["username"],
                json_body={
                    "startDate": "2026-08-01",
                    "endDate": "2026-09-30",
                    "rentPrice": (c2_det or c2).get("rentPrice", price) + 200000,
                    "termsAndConditions": (c2_det or c2).get("termsAndConditions"),
                    "amendmentReason": "Điều chỉnh giá thuê nhẹ theo kỳ gia hạn.",
                    "services": amend_svc,
                },
                req_summary={"contractId": c2["id"]}
            )
            if c3 and c3.get("id"):
                inc("contracts_created")
                inc("contracts_amended")
                ms3 = {}
                make_invoice(ld, c3, "08/2026", ms3, "PAID")
                make_invoice(ld, c3, "09/2026", ms3, "PAID")
                terminate_contract(ld, c3, ms3, refund_mode="REFUND")
            else:
                terminate_contract(ld, c2, ms2, refund_mode="REFUND")

        # Cycle 4: 2026-09 .. 2026-10
        c4, _, _ = create_one("2026-09-01", "2026-10-31", 3)
        if c4:
            ms4 = {}
            make_invoice(ld, c4, "09/2026", ms4, "PAID")
            make_invoice(ld, c4, "10/2026", ms4, "PAID")
            terminate_contract(ld, c4, ms4, refund_mode="CONFIRM_REFUND")

        # Keep ~100 rooms AVAILABLE for browsing (room idx % 9 != 0 gets Cycle 5 ACTIVE)
        if r_global_idx % 9 != 0:
            c5, rep5, linked5 = create_one("2026-09-01", "2027-08-31", 4)
            if c5:
                # Exercise add/remove tenant member on active contract
                if r_global_idx % 10 == 1 and len(t_profiles) >= 2:
                    extra_tp = next((t for t in t_profiles if t["id"] != rep5["id"]), None)
                    if extra_tp:
                        _, add_sc = api.call("phase6_add_contract_tenant", "POST",
                                             f"/api/v1/landlord/contracts/{c5['id']}/tenants/{extra_tp['id']}",
                                             token=ld["token"], actor=ld["username"])
                        if add_sc == 200:
                            inc("contract_tenants_added")
                            if r_global_idx % 20 == 1:
                                _, rm_sc = api.call("phase6_remove_contract_tenant", "DELETE",
                                                    f"/api/v1/landlord/contracts/{c5['id']}/tenants/{extra_tp['id']}",
                                                    token=ld["token"], actor=ld["username"])
                                if rm_sc == 200:
                                    inc("contract_tenants_removed")

                # Real UI Invoice Creation flow: query pending-contracts & GET contract detail before billing 12/2026
                api.call("phase6_pending_contracts", "GET", "/api/v1/landlord/invoices/pending-contracts",
                         token=ld["token"], actor=ld["username"], params={"billingPeriod": "12/2026"})
                c5_fresh, _ = api.call("phase6_get_contract_for_invoice", "GET", f"/api/v1/landlord/contracts/{c5['id']}",
                                       token=ld["token"], actor=ld["username"])
                c5_ref = c5_fresh if (c5_fresh and c5_fresh.get("id")) else c5

                ms5 = {}
                make_invoice(ld, c5_ref, "09/2026", ms5, "PAID", linked5)
                # Mix statuses across 10/2026, 11/2026, 12/2026
                mod = r_global_idx % 6
                if mod == 0:
                    make_invoice(ld, c5_ref, "10/2026", ms5, "PAID", linked5)
                    make_invoice(ld, c5_ref, "11/2026", ms5, "PARTIALLY_PAID", linked5)
                    make_invoice(ld, c5_ref, "12/2026", ms5, "DRAFT", linked5)
                elif mod == 1:
                    make_invoice(ld, c5_ref, "10/2026", ms5, "PAID", linked5)
                    make_invoice(ld, c5_ref, "11/2026", ms5, "UNPAID_TRANSFER", linked5)
                    make_invoice(ld, c5_ref, "12/2026", ms5, "DRAFT_PUBLISH", linked5)
                elif mod == 2:
                    make_invoice(ld, c5_ref, "10/2026", ms5, "CANCELLED", linked5)
                    make_invoice(ld, c5_ref, "11/2026", ms5, "EDIT_THEN_UNPAID", linked5)
                    make_invoice(ld, c5_ref, "12/2026", ms5, "PARTIALLY_PAID", linked5)
                elif mod == 3:
                    make_invoice(ld, c5_ref, "10/2026", ms5, "PAID", linked5)
                    make_invoice(ld, c5_ref, "11/2026", ms5, "DRAFT_PAST_PUBLISH", linked5)
                    make_invoice(ld, c5_ref, "12/2026", ms5, "DRAFT", linked5)
                elif mod == 4:
                    make_invoice(ld, c5_ref, "10/2026", ms5, "PAID", linked5)
                    make_invoice(ld, c5_ref, "11/2026", ms5, "PAID", linked5)
                    make_invoice(ld, c5_ref, "12/2026", ms5, "UNPAID_TRANSFER", linked5)
                else:
                    make_invoice(ld, c5_ref, "10/2026", ms5, "PAID", linked5)
                    make_invoice(ld, c5_ref, "11/2026", ms5, "PARTIALLY_PAID", linked5)
                    make_invoice(ld, c5_ref, "12/2026", ms5, "UNPAID", linked5)

                with extras_lock:
                    active_contracts_for_extras.append((ld, c5, linked5))

    def process_landlord_contracts(ld):
        base = (ld["idx"] - 1) * 10
        for local_i, r in enumerate(ld.get("rooms", [])):
            run_room_contracts(ld, r, base + local_i)

    with ThreadPoolExecutor(max_workers=args.workers) as ex:
        list(ex.map(process_landlord_contracts, landlords))

    print(
        f"Phase 6 done: contracts={stats['contracts_created']} (amended={stats['contracts_amended']}, terminated={stats['contracts_terminated']}), "
        f"invoices={stats['invoices_created']} (PAID={stats['inv_PAID']}, PARTIAL={stats['inv_PARTIALLY_PAID']}, "
        f"UNPAID={stats['inv_UNPAID']}, DRAFT={stats['inv_DRAFT']}, CANCELLED={stats['inv_CANCELLED']}, "
        f"REFUND={stats['inv_REFUND']}, PENDING_REFUND={stats['inv_PENDING_REFUND']})",
        flush=True,
    )

    # =========================================================================
    # PHASE 7: 1,000 Roommate Posts + Applications + Group Chats
    # =========================================================================
    print("Phase 7: Creating 1,000 roommate posts & applications via API...", flush=True)
    post_img_urls = []
    for _ in range(25):
        p = next_image_path()
        with open(p, "rb") as fp:
            ur, _ = api.call(
                "phase7_upload_post_img", "POST", "/api/v1/files/upload",
                token=tenants[0]["token"], actor=tenants[0]["username"],
                params={"folder": "roommate-posts"},
                files=[("file", (os.path.basename(p), fp, "image/jpeg"))],
                req_summary={"file": os.path.basename(p)}
            )
            if ur and ur.get("url"):
                post_img_urls.append(ur["url"])

    # Map tenant userId -> active roomIds they rent (for HAS_ROOM posts)
    tenant_active_rooms = defaultdict(list)
    for ld, c5, linked5 in active_contracts_for_extras:
        if linked5 and c5.get("room", {}).get("id"):
            tenant_active_rooms[linked5["userId"]].append(c5["room"])

    created_posts = []
    posts_lock = threading.Lock()

    def create_posts_for_tenant(tu):
        idx = tu["idx"]
        is_hn = tu["is_hanoi"]
        pid = 1 if is_hn else other_prov_ids[(idx - 161) % len(other_prov_ids)]
        prov_name = "Hà Nội" if pid == 1 else prov_map[pid]["name"]

        # Query tenant's active contracts via API to pick rented room for HAS_ROOM post
        tc_resp, _ = api.call("phase7_get_my_contracts", "GET", "/api/v1/tenant/contracts",
                              token=tu["token"], actor=tu["username"],
                              params={"status": "ACTIVE", "page": 0, "size": 10})
        tc_items = (tc_resp or {}).get("items") or []
        my_rooms = [c["room"] for c in tc_items if c.get("room") and c["room"].get("id")]
        if not my_rooms:
            my_rooms = tenant_active_rooms.get(tu["userId"], [])

        for k in range(5):
            w = rng.choice(hanoi_wards if pid == 1 else wards_by_prov[pid])
            lat = round(w["lat"] + rng.uniform(-0.004, 0.004), 6)
            lng = round(w["lng"] + rng.uniform(-0.004, 0.004), 6)
            use_room = (k == 0 and len(my_rooms) > 0)
            room_obj = my_rooms[0] if use_room else None
            share_price = rng.choice([1500000, 1800000, 2000000, 2500000, 3000000])
            if room_obj and room_obj.get("listedPrice"):
                share_price = max(1000000, int(room_obj["listedPrice"] // 2))
            g_pref = "ANY" if k % 2 == 0 else ("MALE_ONLY" if tu["gender"] == "MALE" else "FEMALE_ONLY")

            payload = {
                "title": (
                    f"Tìm bạn ở ghép {w['name']} - {prov_name} #{idx}-{k+1}"
                    if not use_room
                    else f"Share phòng trọ {room_obj['name']} tại {w['name']} #{idx}-{k+1}"
                ),
                "description": (
                    f"Tìm 1-2 bạn ở ghép khu vực {w['name']}, {prov_name}. "
                    f"Môi trường văn minh, sạch sẽ, chia sẻ chi phí rõ ràng."
                ),
                "postType": "HAS_ROOM" if use_room else "SEARCHING_ROOM",
                "roomId": room_obj["id"] if use_room else None,
                "roomAddress": f"Khu vực {w['name']}, {prov_name}",
                "district": w["name"],
                "city": prov_name,
                "sharePrice": share_price,
                "totalRoomPrice": share_price * 2,
                "neededRoommates": rng.choice([1, 2]),
                "latitude": lat,
                "longitude": lng,
                "radiusKm": rng.choice([2.0, 3.0, 5.0]),
                "genderPreference": g_pref,
                "isNoSmoking": True if k % 3 != 0 else False,
                "isPetFriendly": False if k % 4 != 0 else True,
                "isAutoApprove": (k == 4),
                "imageUrls": [rng.choice(post_img_urls)] if (post_img_urls and not use_room) else [],
            }
            pr, _ = api.call(
                "phase7_create_post", "POST", "/api/v1/tenant/posts",
                token=tu["token"], actor=tu["username"], json_body=payload,
                req_summary={"tenant": tu["username"], "k": k}
            )
            if pr and pr.get("id"):
                inc("roommate_posts")
                with posts_lock:
                    created_posts.append((tu, pr))

    with ThreadPoolExecutor(max_workers=args.workers) as ex:
        list(ex.map(create_posts_for_tenant, tenants))

    # Applications & lifecycle on subset of posts
    print("Phase 7b: Creating roommate applications, approvals & group chats...", flush=True)
    for idx_p, (author, post) in enumerate(created_posts[:450]):
        # Pick 1-2 matching applicants cleanly respecting dealbreakers
        cand_list = [
            t for t in tenants
            if t["userId"] != author["userId"]
            and (post.get("genderPreference") in (None, "ANY") or t["gender"] == ("MALE" if post["genderPreference"] == "MALE_ONLY" else "FEMALE"))
            and (not post.get("isNoSmoking") or not t["smokes"])
            and (post.get("isPetFriendly") is not False or not t["hasPet"])
        ]
        if not cand_list:
            continue
        applicant = cand_list[idx_p % len(cand_list)]
        ar, _ = api.call(
            "phase7_apply_post", "POST", "/api/v1/tenant/applications",
            token=applicant["token"], actor=applicant["username"],
            json_body={
                "postId": post["id"],
                "introMessage": "Chào bạn, mình thấy bài đăng phù hợp và muốn trao đổi thêm để ở ghép.",
                "gender": applicant["gender"],
                "isSmoking": applicant["smokes"],
                "isPet": applicant["hasPet"],
            },
            req_summary={"postId": post["id"], "applicant": applicant["username"]}
        )
        if ar and ar.get("id"):
            inc("roommate_applications")
            if ar.get("status") == "PENDING":
                if idx_p % 4 == 0:
                    _, rsc = api.call(
                        "phase7_reject_app", "POST", f"/api/v1/tenant/applications/{ar['id']}/reject",
                        token=author["token"], actor=author["username"],
                        json_body={"reason": "Hiện nhóm đang ưu tiên lịch sinh hoạt khác."},
                        req_summary={"appId": ar["id"]}
                    )
                    if rsc == 200:
                        inc("apps_rejected")
                else:
                    _, asc = api.call(
                        "phase7_approve_app", "POST", f"/api/v1/tenant/applications/{ar['id']}/approve",
                        token=author["token"], actor=author["username"], req_summary={"appId": ar["id"]}
                    )
                    if asc == 200:
                        inc("apps_approved")
                        # Open roommate group chat & send 2 messages
                        grp, _ = api.call(
                            "phase8_group_chat", "GET", f"/api/v1/conversations/roommate-group/{post['id']}",
                            token=author["token"], actor=author["username"], req_summary={"postId": post["id"]}
                        )
                        if grp and grp.get("id"):
                            inc("group_conversations")
                            api.call("phase8_group_msg", "POST", f"/api/v1/conversations/{grp['id']}/messages",
                                     token=author["token"], actor=author["username"],
                                     json_body={"content": "Chào mừng bạn vào nhóm ở ghép nhé!", "type": "TEXT"})
                            api.call("phase8_group_msg", "POST", f"/api/v1/conversations/{grp['id']}/messages",
                                     token=applicant["token"], actor=applicant["username"],
                                     json_body={"content": "Cảm ơn bạn, cuối tuần mình qua xem phòng nhé.", "type": "TEXT"})
                            inc("chat_messages", 2)

        # Vary post status on some posts
        if idx_p % 15 == 1:
            api.call("phase7_close_post", "POST", f"/api/v1/tenant/posts/{post['id']}/close",
                     token=author["token"], actor=author["username"])
            inc("posts_closed")
            if idx_p % 30 == 1:
                api.call("phase7_reopen_post", "POST", f"/api/v1/tenant/posts/{post['id']}/reopen",
                         token=author["token"], actor=author["username"])
                inc("posts_reopened")
        elif idx_p % 20 == 2:
            api.call("phase7_complete_post", "POST", f"/api/v1/tenant/posts/{post['id']}/complete",
                     token=author["token"], actor=author["username"])
            inc("posts_completed")

    # =========================================================================
    # PHASE 8: Random Other Tables via API (Complaints, Direct Chats, Reports, Notifications)
    # =========================================================================
    print("Phase 8: Creating complaints, direct chats, reports & notification reads...", flush=True)

    complaint_img_urls = []
    for _ in range(10):
        p = next_image_path()
        with open(p, "rb") as fp:
            ur, _ = api.call(
                "phase8_upload_complaint_img", "POST", "/api/v1/files/upload",
                token=tenants[0]["token"], actor=tenants[0]["username"],
                params={"folder": "complaints"},
                files=[("file", (os.path.basename(p), fp, "image/jpeg"))],
                req_summary={"folder": "complaints", "file": os.path.basename(p)}
            )
            if ur and ur.get("url"):
                complaint_img_urls.append(ur["url"])

    report_img_urls = []
    for _ in range(5):
        p = next_image_path()
        with open(p, "rb") as fp:
            ur, _ = api.call(
                "phase8_upload_report_img", "POST", "/api/v1/files/upload",
                token=tenants[0]["token"], actor=tenants[0]["username"],
                params={"folder": "reports"},
                files=[("file", (os.path.basename(p), fp, "image/jpeg"))],
                req_summary={"folder": "reports", "file": os.path.basename(p)}
            )
            if ur and ur.get("url"):
                report_img_urls.append(ur["url"])

    # 8a. Complaints (~250 complaints)
    linked_pairs = [(ld, c5, t) for ld, c5, t in active_contracts_for_extras if t is not None]
    rng.shuffle(linked_pairs)
    complaint_types = ["ELECTRICITY", "WATER", "AIR_CONDITIONER", "SECURITY", "OTHER"]
    severities = ["LOW", "MEDIUM", "HIGH", "URGENT"]
    for i, (ld, c5, tu) in enumerate(linked_pairs[:250]):
        cr, _ = api.call(
            "phase8_create_complaint", "POST", "/api/v1/tenant/complaints",
            token=tu["token"], actor=tu["username"],
            json_body={
                "contractId": c5["id"],
                "type": complaint_types[i % len(complaint_types)],
                "title": f"Phản ánh sự cố phòng {c5['room']['name']} #{i+1}",
                "content": "Thiết bị phòng hoạt động chưa ổn định, nhờ chủ nhà kiểm tra hỗ trợ sớm.",
                "urgency": severities[i % len(severities)],
                "images": complaint_img_urls[i % len(complaint_img_urls)] if (complaint_img_urls and i % 2 == 0) else None,
            },
            req_summary={"contractId": c5["id"], "tenant": tu["username"]}
        )
        if cr and cr.get("id"):
            inc("complaints_created")
            if i % 4 != 0:
                target_st = "RESOLVED" if i % 2 == 0 else ("PROCESSING" if i % 4 == 1 else "REJECTED")
                hr, _ = api.call(
                    "phase8_handle_complaint", "PUT", f"/api/v1/landlord/complaints/{cr['id']}/handle",
                    token=ld["token"], actor=ld["username"],
                    json_body={"status": target_st, "resolutionNote": f"Đã tiếp nhận và cập nhật trạng thái {target_st}."},
                    req_summary={"complaintId": cr["id"], "status": target_st}
                )
                if hr:
                    inc("complaints_handled")

    # 8b. Direct conversations & messages (~200 direct chats)
    for i, (ld, _, tu) in enumerate(linked_pairs[:200]):
        dr, _ = api.call(
            "phase8_direct_chat", "POST", "/api/v1/conversations/direct",
            token=tu["token"], actor=tu["username"],
            json_body={"targetUserId": ld["userId"]},
            req_summary={"from": tu["username"], "to": ld["username"]}
        )
        if dr and dr.get("id"):
            inc("direct_conversations")
            api.call("phase8_direct_msg", "POST", f"/api/v1/conversations/{dr['id']}/messages",
                     token=tu["token"], actor=tu["username"],
                     json_body={"content": "Em chào anh/chị, phòng mình còn trống hoặc cần bổ sung giấy tờ gì không ạ?", "type": "TEXT"})
            api.call("phase8_direct_msg", "POST", f"/api/v1/conversations/{dr['id']}/messages",
                     token=ld["token"], actor=ld["username"],
                     json_body={"content": "Chào em, thông tin hợp đồng anh/chị đã cập nhật đầy đủ trên hệ thống rồi nhé.", "type": "TEXT"})
            inc("chat_messages", 2)

    # 8c. User reports (~60 reports -> Admin GET detail -> DISMISS / WARN_USER / PENDING)
    # Target ONLY landlords[0:15] (unverified + lowest room IDs) so warned landlords sit at the END of both directories & room search
    v_types = ["DEPOSIT_FRAUD", "FAKE_INFO", "HARASSMENT", "OTHER"]
    for i in range(60):
        tu = tenants[i % len(tenants)]
        ld = landlords[i % 15]
        rr, _ = api.call(
            "phase8_create_report", "POST", "/api/v1/reports",
            token=tu["token"], actor=tu["username"],
            json_body={
                "landlordId": ld["userId"],
                "violationType": v_types[i % len(v_types)],
                "description": f"Phản ánh thông tin phòng đăng chưa khớp thực tế lần #{i+1}.",
                "evidenceImages": [report_img_urls[i % len(report_img_urls)]] if report_img_urls else [],
            },
            req_summary={"reporter": tu["username"], "landlord": ld["username"]}
        )
        if rr and rr.get("id"):
            inc("reports_created")
            if i < 40:
                action = "DISMISS" if i % 2 == 0 else "WARN_USER"
                api.call("phase8_admin_get_report", "GET", f"/api/v1/admin/reports/{rr['id']}",
                         token=admin_token, actor="admin")
                note_text = "Quản trị viên đã đánh dấu." if action == "WARN_USER" else "Chưa đủ căn cứ xử phạt."
                er, _ = api.call(
                    "phase8_enforce_report", "POST", f"/api/v1/admin/reports/{rr['id']}/enforce",
                    token=admin_token, actor="admin",
                    json_body={"action": action, "conclusionNote": note_text},
                    req_summary={"reportId": rr["id"], "action": action}
                )
                if er:
                    inc("reports_enforced")

    # 8d. Public search & detail verification calls + notification reads
    pub_rooms, _ = api.call("phase8_public_room_search", "POST", "/api/v1/public/rooms/search",
                            actor="anon", json_body={"page": 0, "size": 10})
    for pr_item in ((pub_rooms or {}).get("items") or [])[:5]:
        api.call("phase8_public_room_detail", "GET", f"/api/v1/public/rooms/{pr_item['id']}", actor="anon")
        inc("public_room_views")

    pub_posts, _ = api.call("phase8_public_post_search", "GET", "/api/v1/tenant/posts/search",
                            actor="anon", params={"page": 0, "size": 10})
    for pp_item in ((pub_posts or {}).get("items") or [])[:5]:
        api.call("phase8_public_post_detail", "GET", f"/api/v1/tenant/posts/{pp_item['id']}", actor="anon")
        inc("public_post_views")

    for tu in tenants[:40]:
        api.call("phase8_read_all_notif", "PATCH", "/api/v1/notifications/read-all",
                 token=tu["token"], actor=tu["username"])
        inc("notifications_read_all")

    err_logger.write_markdown_report()
    elapsed = time.time() - t_start
    print("\n=== HOÀN TẤT SINH DỮ LIỆU QUA API ===", flush=True)
    print(f"Tổng thời gian: {elapsed:.1f}s", flush=True)
    for k, v in sorted(stats.items()):
        print(f"  {k}: {v}", flush=True)
    print(f"Tổng lỗi API ghi nhận: {len(err_logger.errors)} (chi tiết: {ERR_JSONL}, {ERR_MD})", flush=True)


if __name__ == "__main__":
    main()
