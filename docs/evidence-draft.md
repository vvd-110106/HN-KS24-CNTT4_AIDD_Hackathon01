# Bản nháp bằng chứng chạy thật (evidence-draft.md)

## Mục 4.1 – Thứ tự danh sách, lọc theo học viên và xác nhận buổi

Ngày hệ thống (`TUTORHUB_TODAY`): `2026-12-23` (kiểm tra `GET /api/health`).
Dữ liệu mẫu được nạp mới từ `tutorhub-sessions/database/init.sql` (`6` gia sư, `4` học viên, `22` buổi học).

### 1. Kiểm tra `/api/health`
```shell
curl -s -i http://localhost:8080/api/health
```
```text
HTTP/1.1 200 
Content-Type: application/json

{"today":"2026-12-23","ok":true}
```

### 2. Kiểm tra thứ tự danh sách `GET /api/sessions` (trước khi đổi trạng thái)
```shell
curl -s http://localhost:8080/api/sessions
```
```text
Total sessions: 22
#20 | 2026-12-30 | 20:00 | student=4 | PENDING
#18 | 2026-12-29 | 09:00 | student=2 | PENDING
#7  | 2026-12-28 | 10:00 | student=3 | PENDING
#8  | 2026-12-27 | 15:00 | student=4 | CONFIRMED
#5  | 2026-12-26 | 17:00 | student=1 | CONFIRMED
#9  | 2026-12-25 | 08:00 | student=1 | CANCELLED
#21 | 2026-12-24 | 10:00 | student=1 | PENDING
#4  | 2026-12-24 | 14:00 | student=4 | PENDING
#6  | 2026-12-24 | 19:00 | student=2 | CONFIRMED
#1  | 2026-12-23 | 09:00 | student=1 | CONFIRMED
#3  | 2026-12-23 | 09:00 | student=3 | PENDING
#2  | 2026-12-23 | 18:00 | student=2 | PENDING
#10 | 2026-12-22 | 18:00 | student=2 | CONFIRMED
#11 | 2026-12-21 | 16:00 | student=3 | COMPLETED
#22 | 2026-12-21 | 19:00 | student=2 | COMPLETED
#19 | 2026-12-20 | 18:00 | student=3 | PENDING
#12 | 2026-12-19 | 09:00 | student=4 | COMPLETED
#13 | 2026-12-18 | 19:00 | student=2 | COMPLETED
#14 | 2026-12-17 | 17:00 | student=1 | CANCELLED
#15 | 2026-12-16 | 14:00 | student=3 | COMPLETED
#16 | 2026-12-15 | 10:00 | student=4 | CANCELLED
#17 | 2026-12-12 | 15:00 | student=1 | COMPLETED

--- Riêng ngày 2026-12-23 ---
#1 | 2026-12-23 | 09:00-11:00 | CONFIRMED
#3 | 2026-12-23 | 09:00-10:00 | PENDING
#2 | 2026-12-23 | 18:00-20:00 | PENDING
```

### 3. Lọc theo `studentId`, `status` và lọc kết hợp
```shell
curl -s "http://localhost:8080/api/sessions?studentId=3"
```
```text
HTTP/1.1 200
#7  | 2026-12-28 | 10:00 | student=3 | PENDING
#3  | 2026-12-23 | 09:00 | student=3 | PENDING
#11 | 2026-12-21 | 16:00 | student=3 | COMPLETED
#19 | 2026-12-20 | 18:00 | student=3 | PENDING
#15 | 2026-12-16 | 14:00 | student=3 | COMPLETED
```

```shell
curl -s "http://localhost:8080/api/sessions?status=CONFIRMED"
```
```text
HTTP/1.1 200
#8  | 2026-12-27 | 15:00 | student=4 | CONFIRMED
#5  | 2026-12-26 | 17:00 | student=1 | CONFIRMED
#6  | 2026-12-24 | 19:00 | student=2 | CONFIRMED
#1  | 2026-12-23 | 09:00 | student=1 | CONFIRMED
#10 | 2026-12-22 | 18:00 | student=2 | CONFIRMED
```

```shell
curl -s "http://localhost:8080/api/sessions?studentId=1&status=CONFIRMED"
```
```text
HTTP/1.1 200
#5 | 2026-12-26 | 17:00 | student=1 | CONFIRMED
#1 | 2026-12-23 | 09:00 | student=1 | CONFIRMED
```

### 4. Các ca lỗi lọc (`400`, `404`)
```shell
curl -s -i "http://localhost:8080/api/sessions?studentId=abc"
```
```text
HTTP/1.1 400 
Content-Type: application/json

{"error":"studentId must be a positive integer"}
```

```shell
curl -s -i "http://localhost:8080/api/sessions?studentId=0"
```
```text
HTTP/1.1 400 
Content-Type: application/json

{"error":"studentId must be a positive integer"}
```

```shell
curl -s -i "http://localhost:8080/api/sessions?studentId=99"
```
```text
HTTP/1.1 404 
Content-Type: application/json

{"error":"Student not found"}
```

```shell
curl -s -i "http://localhost:8080/api/sessions?status=INVALID&studentId=99"
```
```text
HTTP/1.1 400 
Content-Type: application/json

{"error":"Invalid status filter"}
```

### 5. Xác nhận buổi học `POST /api/sessions/{id}/confirm`
```shell
curl -s -i -X POST http://localhost:8080/api/sessions/2/confirm
```
```text
HTTP/1.1 200 
Content-Type: application/json

{"session":{"id":2,"tutor":{"id":3,"name":"Le Hoang Phuc","subject":"ENGLISH","hourlyRate":180000},"student":{"id":2,"name":"Tran Minh Chau","weeklyHourLimit":8,"points":40},"sessionDate":"2026-12-23","startTime":"18:00","hours":2,"price":360000,"status":"CONFIRMED","extensionCount":0,"extensionFee":0,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"endTime":"20:00"}}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/2/confirm
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Only PENDING sessions can be confirmed"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/1/confirm
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Only PENDING sessions can be confirmed"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/19/confirm
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Cannot confirm a past session"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/999/confirm
```
```text
HTTP/1.1 404 
Content-Type: application/json

{"error":"Session not found"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions/abc/confirm
```
```text
HTTP/1.1 400 
Content-Type: application/json

{"error":"Invalid value for parameter 'id'"}
```

### 6. Kiểm tra hồi quy đặt buổi `POST /api/sessions`
```shell
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":3,"sessionDate":"2026-12-31","startTime":"10:00","hours":1}'
```
```text
HTTP/1.1 201 
Content-Type: application/json

{"session":{"id":23,"tutor":{"id":2,"name":"Tran Bao Ngoc","subject":"MATH","hourlyRate":160000},"student":{"id":3,"name":"Le Bao Anh","weeklyHourLimit":6,"points":0},"sessionDate":"2026-12-31","startTime":"10:00","hours":1,"price":160000,"status":"PENDING","extensionCount":0,"extensionFee":0,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"endTime":"11:00"}}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":4,"sessionDate":"2026-12-31","startTime":"14:00","hours":1}'
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Tutor already has a session on this date"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":4,"studentId":3,"sessionDate":"2026-12-31","startTime":"14:00","hours":1}'
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Student already has a session on this date"}
```

```shell
curl -s -i -X POST http://localhost:8080/api/sessions -H "Content-Type: application/json" -d '{"tutorId":2,"studentId":1,"sessionDate":"2026-12-27","startTime":"10:00","hours":1}'
```
```text
HTTP/1.1 409 
Content-Type: application/json

{"error":"Student weekly hour limit exceeded"}
```

### 7. Kiểm thử giao diện mục 4.1 trên trình duyệt thật (Playwright + Google Chrome profile tạm, do agent thực hiện)
- Mở `http://localhost:5173`: hiển thị `Ngày hệ thống: 2026-12-23`, thứ tự ngày `2026-12-23` là `#1 (Đã xác nhận)`, `#3 (Chờ xác nhận)`, `#2 (Đã xác nhận)`.
- Chọn bộ lọc học viên `Le Bao Anh` (`studentId=3`): hiển thị `#23, #7, #3, #11, #19, #15`.
- Kết hợp chọn trạng thái `Chờ xác nhận` (`PENDING`): hiển thị `#23, #7, #3, #19`.
- Bấm **Xác nhận** buổi quá khứ `#19` (`2026-12-20`): hiện banner lỗi `Cannot confirm a past session` (HTTP 409).
- Bấm **Xác nhận** buổi hợp lệ `#3` (`2026-12-23`): hiện banner thành công `Đã xác nhận buổi #3`, dòng `#3` biến mất khỏi danh sách lọc `PENDING` (còn `#23, #7, #19`).
- Chuyển lọc trạng thái sang `Đã xác nhận` (`CONFIRMED`, vẫn giữ học viên `Le Bao Anh`): buổi `#3` xuất hiện với trạng thái `Đã xác nhận` và không còn nút `Xác nhận`.
- Tải lại trang (`page.reload`): buổi `#3` vẫn là `Đã xác nhận` (không còn nút `Xác nhận`), thứ tự ngày `2026-12-23` vẫn là `#1, #3, #2`.
- Console / Page errors: `Page errors: []` (0 lỗi JS/React; chỉ có log HTTP 409 chủ ý khi bấm `#19` và 404 `/favicon.ico`).

---

## Mục 4.2 – Thêm giờ học và lịch sử thêm giờ

### 1. Kiểm tra MySQL tự tạo bảng `session_extensions` (`ddl-auto=update`)
```text
SHOW TABLES: session_extensions, sessions, students, tutors
DESCRIBE session_extensions:
  id (bigint, PRI, auto_increment), session_id (bigint, MUL/FK), old_end_time (time(6)),
  new_end_time (time(6)), extra_hours (int), fee (bigint), created_date (date)
```

### 2. Kết quả kiểm thử API thật (`curl`)
- `POST /api/sessions/8/extend {"extraHours":2}` (vắt qua mốc 18:00: 17:00–18:00 = 180.000 + 18:00–19:00 = 270.000; buổi thành 4 giờ > 3 giờ):
  `HTTP 200`, `fee: 450000`, `price: 360000` (giữ nguyên), `extensionFee: 450000`, `hours: 4`, `endTime: "19:00"`, `extensionCount: 1`, `history: [{"id":1,"sessionId":8,"oldEndTime":"17:00","newEndTime":"19:00","extraHours":2,"fee":450000,"createdDate":"2026-12-23"}]`.
- `POST /api/sessions/4/extend {"extraHours":1}` (trước 18:00: 16:00–17:00, 100%):
  `HTTP 200`, `fee: 160000`, `hours: 3`, `endTime: "17:00"`, `extensionCount: 1`.
- `POST /api/sessions/6/extend {"extraHours":1}` (từ 18:00 trở đi: 20:00–21:00, 150%, kết thúc đúng `21:00`, HV 2 đúng hạn mức 8/8 giờ tuần):
  `HTTP 200`, `fee: 330000`, `hours: 2`, `endTime: "21:00"`, `extensionCount: 1`.
- `POST /api/sessions/20/extend {"extraHours":1}` (kết thúc quá `21:00`): `HTTP 409`, `{"error":"Extended session cannot end after 21:00"}`.
- `POST /api/sessions/5/extend {"extraHours":1}` (HV 1 vượt hạn mức tuần 6 giờ): `HTTP 409`, `{"error":"Student weekly hour limit exceeded"}`.
- `POST /api/sessions/7/extend {"extraHours":1}` (đã thêm 2 lần, lần 3 bị chặn): `HTTP 409`, `{"error":"Session has reached the maximum of 2 extensions"}`.
- `POST /api/sessions/19/extend {"extraHours":1}` (buổi đã qua `2026-12-20`): `HTTP 409`, `{"error":"Cannot extend a past session"}`.
- `POST /api/sessions/11/extend {"extraHours":1}` (`COMPLETED`) và `#9` (`CANCELLED`): `HTTP 409`, `{"error":"Only PENDING or CONFIRMED sessions can be extended"}`.
- `POST /api/sessions/999/extend {"extraHours":1}` (không tồn tại): `HTTP 404`, `{"error":"Session not found"}`.
- `POST /api/sessions/8/extend {"extraHours":3}` và `{"extraHours":0}`: `HTTP 400`, `{"error":"extraHours must be 1 or 2"}`; `id=abc`: `HTTP 400`, `{"error":"Invalid value for parameter 'id'"}`.
- Kiểm tra không thay đổi khi bị từ chối: `#5` giữ nguyên `hours=2, extCount=0, extFee=0, extensions=[]`; `#20` giữ nguyên `hours=1, extCount=0, extFee=0, extensions=[]`.
- `GET /api/sessions/8/extensions`: `HTTP 200`, trả danh sách 1 bản ghi lịch sử `17:00 -> 19:00`, `fee: 450000`.

### 3. Kiểm thử giao diện mục 4.2 trên trình duyệt thật (Playwright + Chrome profile tạm, do agent thực hiện)
- Mở `http://localhost:5173`, bấm `Lịch sử` ở `#8`: hiển thị `17:00 -> 19:00`, `+2 giờ`, `450.000 VND`, `2026-12-23`.
- Bấm `Thêm giờ` ở `#18` (`09:00–11:00`), chọn `2 giờ` và lưu: banner `Đã thêm 2 giờ cho buổi #18 (phí 300.000 VND)`, dòng `#18` cập nhật `09:00 – 13:00 (4 giờ)`, `600.000 VND`.
- Bấm `Thêm giờ` ở `#20` (`+1 giờ`): banner lỗi `Extended session cannot end after 21:00`.
- Tải lại trang (`page.reload`): `#18` vẫn hiển thị `09:00 – 13:00 (4 giờ)`, `600.000 VND`, bấm `Lịch sử` hiện đầy đủ dòng `11:00 -> 13:00`, `+2 giờ`, `300.000 VND`, `2026-12-23`; `Page errors: []`.
