import os
import random

OUT_SQL = os.path.join(os.path.dirname(__file__), "seed_users.sql")
# BCrypt hash of "123456" matching V2__seed_data.sql
BCRYPT_123456 = "$2a$10$PYpjCqa.Ha48Olk1.ko3zOIB8pNx.qco52BtGMZBFyU0kmnaJEeve"

LAST_NAMES = [
    "Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Huỳnh", "Phan", "Vũ", "Võ",
    "Đặng", "Bùi", "Đỗ", "Hồ", "Ngô", "Dương", "Lý", "Đinh", "Trương", "Mai",
]
MIDDLE_MALE = ["Văn", "Minh", "Đức", "Quang", "Hải", "Tuấn", "Quốc", "Thành", "Hoàng", "Trung", "Gia", "Nhật"]
FIRST_MALE = ["Anh", "Bảo", "Chiến", "Dũng", "Đạt", "Hùng", "Huy", "Khôi", "Kiên", "Long", "Nam", "Phúc", "Quân", "Sơn", "Thành", "Thịnh", "Toàn", "Tuấn", "Tùng", "Việt"]
MIDDLE_FEMALE = ["Thị", "Ngọc", "Minh", "Thu", "Phương", "Thảo", "Khánh", "Thanh", "Bảo", "Hải", "Quỳnh", "Bích"]
FIRST_FEMALE = ["Anh", "Châu", "Dung", "Giang", "Hà", "Hằng", "Hoa", "Hương", "Huyền", "Lan", "Linh", "Mai", "Ngọc", "Nhi", "Phương", "Quỳnh", "Tâm", "Thảo", "Thư", "Trang", "Trâm", "Vy", "Yến"]


def sql_str(val):
    if val is None:
        return "NULL"
    return "'" + str(val).replace("'", "''") + "'"


def make_name(rng, gender):
    ln = rng.choice(LAST_NAMES)
    if gender == "MALE":
        return f"{ln} {rng.choice(MIDDLE_MALE)} {rng.choice(FIRST_MALE)}"
    return f"{ln} {rng.choice(MIDDLE_FEMALE)} {rng.choice(FIRST_FEMALE)}"


def main():
    rng = random.Random(20261223)
    rows = []

    # 1. Admin account (avatar_url will be uploaded locally via API)
    rows.append(
        f"('admin', {sql_str(BCRYPT_123456)}, 'Quản Trị Viên Hệ Thống', 'admin@roomi.vn', "
        f"'0900000001', NULL, '001095000001', '1995-05-10', 'MALE', 'ANY', "
        f"FALSE, FALSE, 'Quản trị viên nền tảng Roomi.', 'ROLE_ADMIN', 'ACTIVE', TRUE, FALSE, 'UNVERIFIED')"
    )

    # 2. 100 Landlords (80% Hanoi bio, 20% other provinces)
    for i in range(1, 101):
        username = f"landlord_{i:03d}"
        gender = "MALE" if i % 3 != 0 else "FEMALE"
        full_name = make_name(rng, gender)
        email = f"{username}@roomi.vn"
        phone = f"0915{i:06d}"
        cccd = f"001085{i:06d}"
        year = rng.randint(1975, 1996)
        month = rng.randint(1, 12)
        day = rng.randint(1, 28)
        dob = f"{year:04d}-{month:02d}-{day:02d}"
        area_note = "Hà Nội" if i <= 80 else rng.choice(["TP. Hồ Chí Minh", "Đà Nẵng", "Hải Phòng", "Cần Thơ", "Bắc Ninh"])
        bio = f"Chủ hệ thống nhà trọ và căn hộ dịch vụ tại {area_note}."
        rows.append(
            f"({sql_str(username)}, {sql_str(BCRYPT_123456)}, {sql_str(full_name)}, {sql_str(email)}, "
            f"{sql_str(phone)}, NULL, {sql_str(cccd)}, {sql_str(dob)}, {sql_str(gender)}, 'ANY', "
            f"FALSE, FALSE, {sql_str(bio)}, 'ROLE_LANDLORD', 'ACTIVE', TRUE, FALSE, 'UNVERIFIED')"
        )

    # 3. 200 Tenants
    for i in range(1, 201):
        username = f"tenant_{i:03d}"
        gender = "MALE" if i % 2 == 1 else "FEMALE"
        full_name = make_name(rng, gender)
        email = f"{username}@roomi.vn"
        phone = f"0985{i:06d}"
        cccd = f"001202{i:06d}"
        year = rng.randint(1996, 2006)
        month = rng.randint(1, 12)
        day = rng.randint(1, 28)
        dob = f"{year:04d}-{month:02d}-{day:02d}"
        gender_pref = rng.choice(["ANY", "MALE_ONLY" if gender == "MALE" else "FEMALE_ONLY", "ANY"])
        smokes = "TRUE" if i % 10 == 0 else "FALSE"
        has_pet = "TRUE" if i % 8 == 0 else "FALSE"
        bio = rng.choice([
            "Sinh viên năm cuối đại học tại Hà Nội, sống gọn gàng, thân thiện.",
            "Nhân viên văn phòng tìm phòng trọ an ninh tốt, giờ giấc linh hoạt.",
            "Kỹ sư phần mềm ưa yên tĩnh, giữ gìn vệ sinh chung.",
            "Chuyên viên kinh doanh, vui vẻ hòa đồng, thanh toán đúng hạn.",
        ])
        rows.append(
            f"({sql_str(username)}, {sql_str(BCRYPT_123456)}, {sql_str(full_name)}, {sql_str(email)}, "
            f"{sql_str(phone)}, NULL, {sql_str(cccd)}, {sql_str(dob)}, {sql_str(gender)}, {sql_str(gender_pref)}, "
            f"{smokes}, {has_pet}, {sql_str(bio)}, 'ROLE_TENANT', 'ACTIVE', TRUE, FALSE, 'UNVERIFIED')"
        )

    with open(OUT_SQL, "w", encoding="utf-8") as f:
        f.write("-- Auto-generated SQL ONLY for `users` table (1 admin + 100 landlords + 200 tenants)\n")
        f.write("-- Default password for all accounts: 123456\n\n")
        f.write(
            "INSERT INTO users (\n"
            "    username, password_hash, full_name, email, phone, avatar_url,\n"
            "    id_card_number, date_of_birth, gender, gender_preference,\n"
            "    smokes, has_pet, bio, role, status, enabled, landlord_verified, landlord_verification_status\n"
            ") VALUES\n"
        )
        f.write(",\n".join(f"    {r}" for r in rows))
        f.write("\nON CONFLICT (username) DO NOTHING;\n")

    print(f"Generated {len(rows)} user rows into {OUT_SQL}")


if __name__ == "__main__":
    main()
