# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 08
- **Họ và tên:**
- **Lớp:**
- **Link repository GitHub:**
- **Hệ điều hành:** (Windows / macOS)
- **Phiên bản Java, Node.js:**

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp buổi học bị rút ngắn do gia sư (mục 4.3):

```text
(Ghi tại đây)
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Thứ tự danh sách, lọc theo học viên, xác nhận buổi)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: thứ tự các buổi ngày `2026-12-23`, lọc học viên 3, `studentId` sai, học viên không tồn tại, xác nhận buổi đã qua, xác nhận buổi không tồn tại).

```shell
# Kiểm thử API thật (curl) trên dữ liệu mẫu init.sql gốc (TUTORHUB_TODAY=2026-12-23)
curl -s http://localhost:8080/api/sessions
curl -s "http://localhost:8080/api/sessions?studentId=3"
curl -s "http://localhost:8080/api/sessions?status=CONFIRMED"
curl -s "http://localhost:8080/api/sessions?studentId=1&status=CONFIRMED"
curl -s -i "http://localhost:8080/api/sessions?studentId=abc"
curl -s -i "http://localhost:8080/api/sessions?studentId=0"
curl -s -i "http://localhost:8080/api/sessions?studentId=99"
curl -s -i "http://localhost:8080/api/sessions?status=INVALID&studentId=99"
curl -s -i -X POST http://localhost:8080/api/sessions/2/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/2/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/1/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/19/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/999/confirm
curl -s -i -X POST http://localhost:8080/api/sessions/abc/confirm
# Hồi quy đặt buổi POST /api/sessions
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":3,"sessionDate":"2026-12-31","startTime":"10:00","hours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":4,"sessionDate":"2026-12-31","startTime":"14:00","hours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":4,"studentId":3,"sessionDate":"2026-12-31","startTime":"14:00","hours":1}'
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":1,"sessionDate":"2026-12-27","startTime":"10:00","hours":1}'
```

```text
[1. Kết quả API curl]
- GET /api/sessions (trước khi đổi trạng thái): HTTP 200, 22 buổi; riêng ngày 2026-12-23 đúng thứ tự:
  #1 (09:00-11:00, CONFIRMED) -> #3 (09:00-10:00, PENDING) -> #2 (18:00-20:00, PENDING)
  Ngày 2026-12-24: #21 (10:00) -> #4 (14:00) -> #6 (19:00); ngày 2026-12-21: #11 (16:00) -> #22 (19:00).
- GET /api/sessions?studentId=3: HTTP 200 -> #7, #3, #11, #19, #15 (giữ đúng thứ tự).
- GET /api/sessions?status=CONFIRMED: HTTP 200 -> #8, #5, #6, #1, #10.
- GET /api/sessions?studentId=1&status=CONFIRMED: HTTP 200 -> #5 (2026-12-26), #1 (2026-12-23).
- GET /api/sessions?studentId=abc: HTTP 400 -> {"error":"studentId must be a positive integer"}
- GET /api/sessions?studentId=0: HTTP 400 -> {"error":"studentId must be a positive integer"}
- GET /api/sessions?studentId=99: HTTP 404 -> {"error":"Student not found"}
- GET /api/sessions?status=INVALID&studentId=99: HTTP 400 -> {"error":"Invalid status filter"}
- POST /api/sessions/2/confirm (hôm nay 2026-12-23, PENDING): HTTP 200 -> session #2 status="CONFIRMED".
- POST /api/sessions/2/confirm (xác nhận lại): HTTP 409 -> {"error":"Only PENDING sessions can be confirmed"}
- POST /api/sessions/1/confirm (đã CONFIRMED): HTTP 409 -> {"error":"Only PENDING sessions can be confirmed"}
- POST /api/sessions/19/confirm (đã qua ngày 2026-12-20): HTTP 409 -> {"error":"Cannot confirm a past session"}
- POST /api/sessions/999/confirm (không tồn tại): HTTP 404 -> {"error":"Session not found"}
- POST /api/sessions/abc/confirm (sai kiểu): HTTP 400 -> {"error":"Invalid value for parameter 'id'"}
- Hồi quy đặt buổi POST /api/sessions: đặt mới hợp lệ (2026-12-31, #23) -> HTTP 201 (price=160000, PENDING);
  trùng gia sư -> HTTP 409; trùng học viên -> HTTP 409; vượt hạn mức tuần HV 1 -> HTTP 409.

[2. Kết quả kiểm thử trình duyệt thật (Playwright + Chrome profile tạm, do agent thực hiện trên http://localhost:5173)]
- Kiểm tra ban đầu: hiển thị "Ngày hệ thống: 2026-12-23", ngày 2026-12-23 đúng thứ tự #1, #3, #2.
- Dùng hai bộ lọc cùng lúc: chọn học viên "Le Bao Anh" (studentId=3) + trạng thái "Chờ xác nhận" (PENDING) -> hiển thị #23, #7, #3, #19.
- Bấm "Xác nhận" trên buổi quá hạn #19 -> hiện banner lỗi "Cannot confirm a past session".
- Bấm "Xác nhận" trên buổi PENDING hợp lệ #3 (2026-12-23) -> hiện banner "Đã xác nhận buổi #3"; #3 biến mất khỏi danh sách PENDING (còn #23, #7, #19).
- Chuyển lọc sang "Đã xác nhận" (CONFIRMED) -> #3 xuất hiện với trạng thái "Đã xác nhận" và không còn nút "Xác nhận".
- Tải lại trang (reload): buổi #3 vẫn giữ nguyên trạng thái "Đã xác nhận" (không còn nút "Xác nhận"), ngày 2026-12-23 vẫn đúng thứ tự #1, #3, #2; 0 lỗi JavaScript/React (Page errors: []).

[3. Kiểm thử tự động & build]
- ./gradlew test: 18/18 PASS (SessionServiceTest: 14, SessionControllerTest: 4).
- frontend npm run build: thành công (built in 555ms).
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Thêm giờ và lịch sử)

Ghi các ca: giờ thêm trước 18:00, giờ thêm vắt qua mốc 18:00, buổi dài hơn 3 giờ sau khi thêm, kết thúc đúng 21:00, kết thúc sau 21:00, vượt hạn mức giờ/tuần, thêm giờ lần 3, số giờ thêm sai, buổi đã qua, xem lịch sử.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn thành buổi, điểm thưởng và báo cáo)

Ghi các ca: hoàn thành không dùng điểm, dùng điểm, dùng đúng mức tối đa, dùng quá 30%, dùng quá số điểm đang có, số điểm sai, buổi chưa tới ngày, buổi rút ngắn do gia sư (theo quyết định của bạn), báo cáo một khoảng ngày, báo cáo sai tham số.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
(Dán kết quả tại đây)
```
