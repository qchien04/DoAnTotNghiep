param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$DbHost = "localhost",
    [string]$DbPort = "5432",
    [string]$DbName = "rental_room_management",
    [string]$DbUser = "chien",
    [string]$DbPass = "140704",
    [string]$PsqlPath = "D:\PostgreSQL\bin\psql.exe",
    [int]$Workers = 8
)

$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RootDir = Split-Path -Parent $ScriptDir
$UploadsDir = Join-Path $RootDir "backend\uploads"

Write-Host "=== 1. Dọn thư mục ảnh upload cũ: $UploadsDir ===" -ForegroundColor Cyan
foreach ($sub in @("avatars", "complaints", "reports", "roommate-posts", "chat", "rooms", "secure\rooms", "secure\landlord_verifications", "secure\kyc")) {
    $target = Join-Path $UploadsDir $sub
    if (Test-Path $target) {
        Get-ChildItem -Path $target -Force -ErrorAction SilentlyContinue | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
    }
}

Write-Host "=== 2. Dọn sạch toàn bộ bảng DB ($DbName) ===" -ForegroundColor Cyan
$env:PGPASSWORD = $DbPass
& $PsqlPath -h $DbHost -p $DbPort -U $DbUser -d $DbName -c "TRUNCATE TABLE reports, chat_messages, conversation_participants, conversations, roommate_applications, roommate_post_images, roommate_posts, landlord_verification_documents, landlord_verifications, notifications, complaints, invoice_items, invoices, tenant_link_invitations, contract_services, contract_tenants, contracts, tenants, room_services, services, room_audit_logs, room_images, rooms, buildings, refresh_tokens, users RESTART IDENTITY CASCADE;"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "=== 3. Sinh & nạp SQL tài khoản (users) ===" -ForegroundColor Cyan
python (Join-Path $ScriptDir "generate_users_sql.py")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& $PsqlPath -h $DbHost -p $DbPort -U $DbUser -d $DbName -f (Join-Path $ScriptDir "seed_users.sql")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "=== 4. Chạy seed dữ liệu qua API ($BaseUrl) ===" -ForegroundColor Cyan
python (Join-Path $ScriptDir "seed_via_api.py") --base-url $BaseUrl --workers $Workers
exit $LASTEXITCODE
