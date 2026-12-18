# Đặc tả kỹ thuật hệ thống `tutorhub-sessions` (SPEC.md)

Tài liệu này đặc tả chi tiết toàn bộ yêu cầu chức năng, API, dữ liệu, mã lỗi, trường hợp biên và phạm vi không thực hiện cho các mục **4.1, 4.2, 4.3** của đề bài Hackathon 01 (Mã đề 08).

---

## 1. Quy tắc nghiệp vụ nền tảng (giữ nguyên và xuyên suốt)

1. **Khung giờ hoạt động:** `08:00` – `21:00` (`OPENING_TIME = 08:00`, `CLOSING_TIME = 21:00`).
2. **Đặt buổi mới (`POST /api/sessions` hiện có):**
   - Giờ bắt đầu (`startTime`) phải là giờ tròn (`HH:00`).
   - Số giờ đặt ban đầu (`hours`) chỉ nhận `1`, `2` hoặc `3`.
   - Kết thúc đúng `21:00` được phép (`startTime.getHour() + hours <= 21`).
   - Mỗi gia sư tối đa `1` buổi/ngày và mỗi học viên tối đa `1` buổi/ngày (không tính buổi `CANCELLED`).
3. **Tuần tính hạn mức giờ:** Tính từ **Thứ Hai (`MONDAY`) đến Chủ Nhật (`SUNDAY`)** chứa `sessionDate`.
4. **Quy ước trạng thái `CANCELLED`:** Buổi `CANCELLED` không tính vào bất kỳ ràng buộc nào (trùng ngày, tổng giờ tuần). Các buổi `PENDING`, `CONFIRMED`, `COMPLETED` đều được tính.
5. **Ngày hệ thống (`TODAY`):** Lấy duy nhất qua `SessionService.getToday()` (đọc `TUTORHUB_TODAY` trong `.env`, mặc định `2026-12-23`), không dùng `LocalDate.now()`.
6. **Kiểu tính toán:** Tiền tính bằng `long` (VND), điểm tính bằng `int`/`long`, tỷ lệ tính bằng số nguyên làm tròn half-up. Không dùng `double`/`float`.
7. **Định dạng lỗi & thứ tự kiểm tra:**
   - Mọi phản hồi lỗi có cấu trúc JSON: `{"error": "<thông báo lỗi>"}`.
   - Thứ tự kiểm tra bắt buộc: **`400` (dữ liệu đầu vào sai/thiếu/sai kiểu) → `404` (không tìm thấy tài nguyên) → `409` (vi phạm trạng thái hoặc quy tắc nghiệp vụ)**.
   - `GlobalExceptionHandler` bắt thêm `MethodArgumentTypeMismatchException` và `MissingServletRequestParameterException` để luôn trả `400` kèm `{"error": "..."}`.

---

## 2. Mục 4.1 – Thứ tự danh sách, lọc theo học viên và xác nhận buổi

### 2.1. Lấy danh sách buổi học (sửa thứ tự + lọc theo học viên)

- **API:** `GET /api/sessions`
- **Đầu vào (Query parameters – đều tùy chọn, dùng chung được với nhau):**
  - `status` (`String`, tùy chọn): một trong `PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`. Nếu rỗng hoặc không truyền → không lọc theo trạng thái.
  - `studentId` (`String`, tùy chọn): ID học viên cần lọc; phải là số nguyên dương (`> 0`, khớp chuỗi chữ số dương hợp lệ). Nếu rỗng hoặc không truyền → không lọc theo học viên.
- **Quy tắc xử lý:**
  1. Kiểm tra `status` (nếu có): không thuộc enum `SessionStatus` → `400`.
  2. Kiểm tra `studentId` (nếu có): không phải số nguyên dương (ví dụ `abc`, `0`, `-1`, `1.5`, vượt `Long`) → `400`.
  3. Nếu có `studentId` hợp lệ: kiểm tra tồn tại qua `studentRepository.existsById(studentId)`; không tồn tại → `404`.
  4. Truy vấn danh sách sắp xếp theo thứ tự **`sessionDate DESC, startTime ASC, id ASC`** (sửa từ `findAllByOrderBySessionDateDescStartTimeDescIdDesc` thành **`findAllByOrderBySessionDateDescStartTimeAscIdAsc`**, sửa cả `StartTimeDesc → StartTimeAsc` lẫn `IdDesc → IdAsc`).
  5. Áp dụng lọc `status` và/hoặc `studentId` (nếu có) nhưng **giữ nguyên thứ tự** `sessionDate DESC, startTime ASC, id ASC`.
- **Đầu ra (`200 OK`):**
  ```json
  {
    "sessions": [
      {
        "id": 1,
        "tutor": { "id": 1, "name": "...", "subject": "MATH", "hourlyRate": 200000 },
        "student": { "id": 1, "name": "...", "weeklyHourLimit": 6, "points": 120 },
        "sessionDate": "2026-12-23",
        "startTime": "09:00",
        "endTime": "11:00",
        "hours": 2,
        "price": 400000,
        "status": "CONFIRMED",
        "extensionCount": 0,
        "extensionFee": 0,
        "pointsUsed": 0,
        "paidAmount": 0,
        "pointsEarned": 0,
        "completedDate": null,
        "actualHours": null
      }
    ]
  }
  ```
- **Bảng mã lỗi:**

| Mã HTTP | Điều kiện kích hoạt | Ví dụ phản hồi |
|---|---|---|
| `400` | `status` không thuộc `PENDING/CONFIRMED/COMPLETED/CANCELLED` | `{"error": "Invalid status filter"}` |
| `400` | `studentId` không phải số nguyên dương (`abc`, `0`, `-2`, `1.5`) | `{"error": "studentId must be a positive integer"}` |
| `404` | `studentId` là số nguyên dương nhưng không tìm thấy học viên | `{"error": "Student not found"}` |
| `409` | Không áp dụng cho endpoint đọc này | — |

- **Trường hợp biên:**
  - Cùng ngày `2026-12-23` có 3 buổi `#1` (`09:00`), `#2` (`18:00`), `#3` (`09:00`) → thứ tự trả về phải là `#1`, `#3`, `#2` (`startTime ASC`, trùng giờ thì `id ASC`).
  - Lọc `status` kết hợp `studentId` (VD `studentId=3&status=PENDING`) vẫn giữ đúng thứ tự `sessionDate DESC, startTime ASC, id ASC`.
  - Học viên tồn tại nhưng không có buổi nào khớp bộ lọc → `200 OK` với `{"sessions": []}`.
  - Truyền đồng thời `status=INVALID` và `studentId=999` → ưu tiên trả `400` (theo thứ tự `400 -> 404`).

---

### 2.2. Xác nhận buổi học

- **API:** `POST /api/sessions/{id}/confirm`
- **Đầu vào:**
  - Path variable `id`: ID buổi học (số nguyên dương `> 0`).
  - Body: không yêu cầu.
- **Quy tắc xử lý (`400 -> 404 -> 409`):**
  1. `id` không phải số nguyên dương (`abc`, `0`, `-1`) → `400`.
  2. Không tìm thấy buổi với `id` → `404`.
  3. Buổi có trạng thái khác `PENDING` (`CONFIRMED`, `COMPLETED`, `CANCELLED`) → `409`.
  4. `session.sessionDate.isBefore(getToday())` (buổi đã qua ngày so với `TODAY`) → `409`.
  5. Cập nhật `session.status = CONFIRMED` và lưu vào DB.
- **Đầu ra (`200 OK`):**
  ```json
  {
    "session": { "id": 2, "status": "CONFIRMED", "...": "..." }
  }
  ```
- **Bảng mã lỗi:**

| Mã HTTP | Điều kiện kích hoạt | Ví dụ phản hồi |
|---|---|---|
| `400` | `id` sai kiểu hoặc `<= 0` | `{"error": "Invalid session id"}` |
| `404` | Không tìm thấy buổi học | `{"error": "Session not found"}` |
| `409` | Trạng thái không phải `PENDING` (`CONFIRMED`, `COMPLETED`, `CANCELLED`) | `{"error": "Only PENDING sessions can be confirmed"}` |
| `409` | Ngày buổi học nhỏ hơn `TODAY` (`sessionDate < TODAY`) | `{"error": "Cannot confirm a past session"}` |

- **Trường hợp biên:**
  - Buổi diễn ra đúng hôm nay (`sessionDate == TODAY`, trạng thái `PENDING`, VD `#2`, `#3`) → **xác nhận được (`200`)**.
  - Buổi có `sessionDate < TODAY` và trạng thái `PENDING` (VD `#19`, ngày `2026-12-20`) → **chặn (`409`)**.
  - Buổi đã `CONFIRMED` (`#1`), `COMPLETED` (`#11`) hoặc `CANCELLED` (`#9`) → **chặn (`409`)**.

### 2.3. Giao diện mục 4.1
- Bổ sung dropdown chọn học viên (`Tất cả học viên` + danh sách từ `GET /api/students`) nằm cạnh dropdown trạng thái; thay đổi một trong hai đều gọi `GET /api/sessions` với đủ tham số đang chọn.
- Hiển thị danh sách buổi đúng thứ tự backend trả về.
- Bổ sung nút **"Xác nhận"** trên các buổi đang ở trạng thái `PENDING` (gọi `POST /api/sessions/{id}/confirm`, hiển thị banner thành công/lỗi và tải lại danh sách).

### 2.4. Phạm vi KHÔNG làm (mục 4.1)
- Không thêm phân trang, không tìm kiếm theo tên/môn học, không thêm thao tác huỷ buổi hay đổi trạng thái ngược từ `CONFIRMED` về `PENDING`.

---

## 3. Mục 4.2 – Thêm giờ học và lịch sử thêm giờ

### 3.1. Thiết kế bảng lịch sử thêm giờ (`session_extensions`)

Tạo entity `SessionExtension` ánh xạ bảng `session_extensions` (tự tạo lại khi chạy lại `init.sql` nhờ `spring.jpa.hibernate.ddl-auto=update`):

| Cột MySQL | Kiểu MySQL | Thuộc tính Java | Ràng buộc & Ý nghĩa |
|---|---|---|---|
| `id` | `BIGINT AUTO_INCREMENT` | `Long id` | Khoá chính |
| `session_id` | `BIGINT` | `TutoringSession session` (hoặc `@JoinColumn(name = "session_id", nullable = false)`) | `NOT NULL`, khoá ngoại `FK -> sessions(id)` |
| `old_end_time` | `TIME` | `LocalTime oldEndTime` | `NOT NULL`, giờ kết thúc trước khi thêm (`@JsonFormat(pattern = "HH:mm")`) |
| `new_end_time` | `TIME` | `LocalTime newEndTime` | `NOT NULL`, giờ kết thúc sau khi thêm (`@JsonFormat(pattern = "HH:mm")`) |
| `extra_hours` | `INT` | `int extraHours` | `NOT NULL`, số giờ thêm (`1` hoặc `2`) |
| `fee` | `BIGINT` | `long fee` | `NOT NULL`, phí của lần thêm giờ này (VND) |
| `created_date` | `DATE` | `LocalDate createdDate` | `NOT NULL`, ngày thực hiện thêm giờ (`SessionService.getToday()`) |

DTO / JSON trả ra cho mỗi mục lịch sử:
```json
{
  "id": 1,
  "sessionId": 8,
  "oldEndTime": "17:00",
  "newEndTime": "19:00",
  "extraHours": 2,
  "fee": 450000,
  "createdDate": "2026-12-23"
}
```

---

### 3.2. Thêm giờ cho buổi học

- **API:** `POST /api/sessions/{id}/extend`
- **Đầu vào:**
  - Path variable `id`: ID buổi học (số nguyên dương `> 0`).
  - Body JSON:
    ```json
    { "extraHours": 2 }
    ```
- **Quy tắc xử lý (`400 -> 404 -> 409`, thực thi trong `@Transactional`):**
  1. Kiểm tra `id` phải là số nguyên dương → sai trả `400`.
  2. Kiểm tra body không `null`, `extraHours` không `null` và chỉ nhận `1` hoặc `2` → sai trả `400`.
  3. Tìm buổi theo `id` → không thấy trả `404`.
  4. Kiểm tra trạng thái: chỉ cho phép `PENDING` hoặc `CONFIRMED`; nếu `COMPLETED` hoặc `CANCELLED` → `409`.
  5. Kiểm tra ngày học: `session.sessionDate.isBefore(getToday())` → `409` (buổi hôm nay `sessionDate == TODAY` được phép).
  6. Kiểm tra số lần thêm giờ: tối đa `2` lần; nếu `session.extensionCount >= 2` → `409`.
  7. Kiểm tra giờ đóng cửa `21:00` **bằng số giờ nguyên** (không dùng `LocalTime.plusHours` để tránh quấn vòng qua `00:00`):
     - `oldEndHour = session.startTime.getHour() + session.hours`
     - `newHours = session.hours + extraHours`
     - `newEndHour = session.startTime.getHour() + newHours`
     - Nếu `newEndHour > 21` → `409` (đúng `21:00` tức `newEndHour == 21` được phép; sau khi thêm giờ buổi **có thể dài hơn 3 giờ**).
  8. Kiểm tra hạn mức giờ tuần (Thứ Hai–Chủ Nhật chứa `session.sessionDate`, không tính `CANCELLED`, không tính tuần khác):
     - Tính `otherHoursInWeek = bookedHoursInWeek(session.student.id, session.sessionDate, session.id)` (truyền `ignoredSessionId = session.id` để **loại trừ chính buổi đang thêm**, tránh đếm trùng).
     - Nếu `otherHoursInWeek + newHours > session.student.weeklyHourLimit` → `409` (bằng đúng hạn mức tuần được phép).
  9. Tính phí thêm giờ `fee` (`long` VND), tính riêng từng giờ theo giờ bắt đầu của giờ đó:
     - Lặp `h` từ `oldEndHour` đến `oldEndHour + extraHours - 1`:
       - Nếu `h < 18`: cộng `(long) hourlyRate` (`100%` giá giờ gia sư).
       - Nếu `h >= 18`: cộng `((long) hourlyRate * 150L) / 100L` (`150%` giá giờ gia sư).
  10. Cập nhật và lưu trong cùng transaction:
      - `oldEndTime = LocalTime.of(oldEndHour, 0)`, `newEndTime = LocalTime.of(newEndHour, 0)`.
      - `session.hours = newHours`
      - `session.extensionCount = session.extensionCount + 1`
      - `session.extensionFee = (int) ((long) session.extensionFee + fee)` (`price` gốc giữ nguyên).
      - Lưu `SessionExtension(session, oldEndTime, newEndTime, extraHours, fee, getToday())`.
      - Tải danh sách lịch sử của buổi sắp xếp theo `id ASC`.
- **Đầu ra (`200 OK`):**
  ```json
  {
    "session": { "...": "..." },
    "fee": 450000,
    "history": [
      {
        "id": 1,
        "sessionId": 8,
        "oldEndTime": "17:00",
        "newEndTime": "19:00",
        "extraHours": 2,
        "fee": 450000,
        "createdDate": "2026-12-23"
      }
    ]
  }
  ```
- **Bảng mã lỗi:**

| Mã HTTP | Điều kiện kích hoạt | Ví dụ phản hồi |
|---|---|---|
| `400` | `id` sai kiểu hoặc `<= 0` | `{"error": "Invalid session id"}` |
| `400` | Thiếu body / JSON sai / `extraHours` không phải `1` hoặc `2` (`null`, `0`, `-1`, `3`) | `{"error": "extraHours must be 1 or 2"}` |
| `404` | Không tìm thấy buổi học | `{"error": "Session not found"}` |
| `409` | Buổi ở trạng thái `COMPLETED` hoặc `CANCELLED` | `{"error": "Only PENDING or CONFIRMED sessions can be extended"}` |
| `409` | `sessionDate < TODAY` | `{"error": "Cannot extend a past session"}` |
| `409` | `extensionCount >= 2` (đã thêm đủ 2 lần) | `{"error": "Session has reached the maximum of 2 extensions"}` |
| `409` | `startTime.getHour() + hours + extraHours > 21` (vượt `21:00`) | `{"error": "Extended session cannot end after 21:00"}` |
| `409` | `bookedHoursInWeek(studentId, sessionDate, sessionId) + newHours > weeklyHourLimit` | `{"error": "Student weekly hour limit exceeded"}` |

---

### 3.3. Xem lịch sử thêm giờ của buổi học

- **API:** `GET /api/sessions/{id}/extensions`
- **Đầu vào:** Path variable `id` (số nguyên dương `> 0`).
- **Quy tắc xử lý:**
  1. `id` không phải số nguyên dương → `400`.
  2. Buổi không tồn tại (`!sessionRepository.existsById(id)`) → `404`.
  3. Trả danh sách lịch sử của buổi sắp xếp theo `id ASC` (rỗng nếu chưa có bản ghi lịch sử nào).
- **Đầu ra (`200 OK`):**
  ```json
  {
    "sessionId": 8,
    "extensions": [
      {
        "id": 1,
        "sessionId": 8,
        "oldEndTime": "17:00",
        "newEndTime": "19:00",
        "extraHours": 2,
        "fee": 450000,
        "createdDate": "2026-12-23"
      }
    ]
  }
  ```
- **Bảng mã lỗi:** `400` (`id` sai kiểu/`<= 0`), `404` (buổi không tồn tại).

### 3.4. Trường hợp biên (mục 4.2)
- Giờ thêm hoàn toàn trước `18:00` (VD `#4` `14:00–16:00`, gia sư `160.000`/h, thêm `1` giờ `16:00–17:00`) → `fee = 160.000` (`100%`).
- Giờ thêm vắt qua mốc `18:00` và buổi dài hơn 3 giờ sau khi thêm (VD `#8` `15:00–17:00`, gia sư `180.000`/h, thêm `2` giờ: `17:00–18:00` tính `180.000` + `18:00–19:00` tính `270.000`) → `fee = 450.000`, `hours = 4`, `endTime = "19:00"`.
- Giờ thêm hoàn toàn từ `18:00` trở đi và kết thúc đúng `21:00`, đồng thời chạm đúng hạn mức tuần (VD `#6` `19:00–20:00`, gia sư `220.000`/h, HV 2 hạn mức `8` giờ đang có `7` giờ tuần `12-21..12-27`, thêm `1` giờ `20:00–21:00`) → được phép (`200`), `fee = 330.000` (`150%`), tổng giờ tuần = `8/8`.
- Kết thúc sau `21:00` (VD `#20` `20:00–21:00` thêm `1` giờ → `22:00`) → `409`.
- Vượt hạn mức tuần (VD HV 1 hạn mức `6` giờ đang có `#1` 2h + `#21` 2h + `#5` 2h = `6` giờ tuần `12-21..12-27`, buổi `#9` bị `CANCELLED` không tính; thêm `1` giờ cho `#5` → `7 > 6`) → `409`.
- Buổi tuần khác (VD `#18` ngày `2026-12-29` thuộc tuần `12-28..01-03`) không bị cộng vào tuần `12-21..12-27`.
- Thêm giờ lần 3 (VD `#7` đã có `extensionCount = 2`) → `409`.
- Buổi đúng hôm nay (`sessionDate == TODAY`, VD `#3`) → được phép (`200`).
- Buổi đã qua ngày (`sessionDate < TODAY`, VD `#10`, `#19`) → `409`.
- Buổi đã `COMPLETED` (`#11`) hoặc `CANCELLED` (`#9`) → `409`.
- `extraHours` bằng `0`, `-1`, `3`, `null` → `400`.

### 3.5. Giao diện mục 4.2
- Trên mỗi buổi `PENDING` hoặc `CONFIRMED` cho phép mở thao tác **Thêm giờ** (chọn `1` hoặc `2` giờ) và nút **Lịch sử** để gọi `GET /api/sessions/{id}/extensions` hiển thị bảng chi tiết từng lần thêm giờ (`giờ kết thúc cũ → mới`, `số giờ thêm`, `phí`, `ngày thêm`).

### 3.6. Phạm vi KHÔNG làm (mục 4.2)
- Không cho phép thêm số giờ lẻ (0.5 giờ) hoặc `extraHours > 2`, không hoàn tác/xoá lịch sử thêm giờ, không đổi giờ bắt đầu hay đổi ngày học.

---

## 4. Mục 4.3 – Hoàn thành buổi học, điểm thưởng và báo cáo

### 4.1. Cột mới trên bảng `sessions`
- Thêm thuộc tính `actualHours` (`Integer`, `@Column(name = "actual_hours")`, nullable) vào `TutoringSession` (tự tạo cột `actual_hours INT NULL` nhờ `ddl-auto=update`). Các buổi chưa hoàn thành và buổi `COMPLETED` có sẵn trong `init.sql` có giá trị `NULL`.

---

### 4.2. Hoàn thành buổi học (kèm dùng/tích điểm thưởng và `actualHours`)

- **API:** `POST /api/sessions/{id}/complete`
- **Đầu vào:**
  - Path variable `id`: ID buổi học (số nguyên dương `> 0`).
  - Body JSON (tùy chọn; gửi `{}` hoặc bỏ trống tương đương `pointsToUse = 0`, `actualHours = null`):
    ```json
    {
      "pointsToUse": 40,
      "actualHours": 2
    }
    ```
    - `pointsToUse` (`Integer`, tùy chọn, mặc định `0`): số điểm học viên muốn dùng (`>= 0`).
    - `actualHours` (`Integer`, tùy chọn, mặc định bằng `session.hours`): số giờ gia sư dạy thực tế (`1 <= actualHours <= session.hours`).
- **Quy tắc xử lý (`400 -> 404 -> 409`, thực thi trong `@Transactional`):**
  1. Kiểm tra `id` phải là số nguyên dương → sai trả `400`.
  2. Lấy `pointsToUse = (request != null && request.getPointsToUse() != null) ? request.getPointsToUse() : 0`. Nếu `pointsToUse < 0` → `400`.
  3. Lấy `actualHours = (request != null) ? request.getActualHours() : null`. Nếu `actualHours != null && actualHours < 1` → `400`.
  4. Tìm buổi theo `id` → không thấy trả `404`.
  5. Nếu `actualHours != null && actualHours > session.getHours()` → `400` (`actualHours` ngoài khoảng `[1, session.hours]`).
  6. Kiểm tra trạng thái: chỉ hoàn thành buổi `CONFIRMED`; nếu `PENDING`, `COMPLETED` hoặc `CANCELLED` → `409`.
  7. Kiểm tra ngày học: `session.sessionDate.isAfter(getToday())` (`sessionDate > TODAY`) → `409` (`sessionDate == TODAY` và `sessionDate < TODAY` đều hoàn thành được).
  8. Tính tiền và giới hạn điểm bằng **`long` (VND)** (không dùng `double`/`float`):
     - `effectiveActualHours = (actualHours != null) ? actualHours : session.getHours()`
     - `missingHours = session.getHours() - effectiveActualHours`
     - `shortenedDiscount = (long) missingHours * (long) session.getTutor().getHourlyRate()`
     - `totalAmount = (long) session.getPrice() + (long) session.getExtensionFee() - shortenedDiscount`
     - `maxPoints = (totalAmount * 30L) / 100_000L` *(phần nguyên của `totalAmount * 30% / 1.000`)*
  9. Kiểm tra ràng buộc dùng điểm:
     - Nếu `pointsToUse > maxPoints` → `409` (vượt trần 30% tổng tiền).
     - Nếu `pointsToUse > session.getStudent().getPoints()` → `409` (vượt số điểm đang có của học viên).
  10. Tính thực trả và điểm thưởng mới:
      - `paidAmount = totalAmount - (long) pointsToUse * 1_000L` *(`1 điểm = 1.000 VND`)*
      - `pointsEarned = paidAmount / 10_000L` *(phần nguyên của `paidAmount / 10.000`)*
      - `newStudentPoints = session.getStudent().getPoints() - pointsToUse + (int) pointsEarned`
  11. Cập nhật và lưu trong cùng transaction:
      - `session.status = COMPLETED`
      - `session.actualHours = effectiveActualHours`
      - `session.pointsUsed = pointsToUse`
      - `session.paidAmount = (int) paidAmount`
      - `session.pointsEarned = (int) pointsEarned`
      - `session.completedDate = getToday()`
      - `student.points = newStudentPoints`
- **Đầu ra (`200 OK`):**
  ```json
  {
    "session": {
      "id": 10,
      "status": "COMPLETED",
      "actualHours": 2,
      "pointsUsed": 40,
      "paidAmount": 460000,
      "pointsEarned": 46,
      "completedDate": "2026-12-23",
      "...": "..."
    },
    "studentPoints": 46,
    "totalAmount": 500000,
    "maxPoints": 150
  }
  ```
- **Bảng mã lỗi:**

| Mã HTTP | Điều kiện kích hoạt | Ví dụ phản hồi |
|---|---|---|
| `400` | `id` sai kiểu hoặc `<= 0` | `{"error": "Invalid session id"}` |
| `400` | JSON sai cú pháp | `{"error": "Invalid JSON payload"}` |
| `400` | `pointsToUse < 0` | `{"error": "pointsToUse must be a non-negative integer"}` |
| `400` | `actualHours` không nằm trong `1..session.hours` (`<= 0` hoặc `> hours`) | `{"error": "actualHours must be between 1 and session hours"}` |
| `404` | Không tìm thấy buổi học | `{"error": "Session not found"}` |
| `409` | Trạng thái không phải `CONFIRMED` (`PENDING`, `COMPLETED`, `CANCELLED`) | `{"error": "Only CONFIRMED sessions can be completed"}` |
| `409` | Buổi chưa tới ngày học (`sessionDate > TODAY`) | `{"error": "Cannot complete a future session"}` |
| `409` | `pointsToUse > maxPoints` (vượt trần 30% tổng tiền) | `{"error": "pointsToUse exceeds the 30% limit"}` |
| `409` | `pointsToUse > student.points` (không đủ điểm hiện có) | `{"error": "Student does not have enough points"}` |

- **Trường hợp biên:**
  - Hoàn thành đúng ngày `TODAY` (`sessionDate == TODAY`, VD `#1`) → **được phép (`200`)**.
  - Hoàn thành buổi `CONFIRMED` trong quá khứ (`sessionDate < TODAY`, VD `#10`) → **được phép (`200`)**.
  - Buổi chưa tới ngày (`sessionDate > TODAY`, VD `#5` ngày `2026-12-26`) → **chặn (`409`)**.
  - Hoàn thành không dùng điểm (`pointsToUse = 0` hoặc bỏ trống `{}`) → `paidAmount = totalAmount`, cộng `pointsEarned` vào điểm học viên.
  - Hoàn thành dùng đúng mức tối đa `maxPoints` (VD `#1` `totalAmount = 400.000`, `maxPoints = 120`, HV 1 có đúng `120` điểm → dùng `120` điểm, `paidAmount = 280.000`, `pointsEarned = 28`, điểm mới = `28`) → **được phép (`200`)**.
  - Dùng quá 30% (VD `#1` với `actualHours = 1`, `totalAmount = 200.000`, `maxPoints = 60`, HV 1 có `120` điểm nhưng nhập `61`) → `409`.
  - Dùng quá số điểm đang có (VD `#10` `maxPoints = 150`, HV 2 có `40` điểm nhưng nhập `41`) → `409`.
  - Sau khi buổi đã `COMPLETED`: gọi lại `confirm`, `extend` hoặc `complete` đều trả **`409`**.
  - Không nhập `actualHours`: kết quả tính trên đúng `price + extensionFee` như đề bài, không làm đổi hành vi mặc định.

---

### 4.3. Báo cáo tổng hợp theo khoảng ngày

- **API:** `GET /api/reports/summary?from=YYYY-MM-DD&to=YYYY-MM-DD`
- **Đầu vào (Query parameters bắt buộc):**
  - `from` (`String`, bắt buộc): ngày bắt đầu dạng `YYYY-MM-DD`.
  - `to` (`String`, bắt buộc): ngày kết thúc dạng `YYYY-MM-DD`.
- **Quy tắc xử lý:**
  1. Kiểm tra `from` và `to` bằng `parseStrictDate` (thiếu, sai định dạng `YYYY-MM-DD`, ngày lịch không tồn tại như `2026-02-30`) → `400`.
  2. Nếu `from.isAfter(to)` → `400`.
  3. Lọc các buổi có `sessionDate` nằm trong đoạn `[from, to]` (**gồm cả hai đầu `from` và `to`**).
  4. **Chỉ đếm** các buổi có trạng thái `COMPLETED` và `CANCELLED` (bỏ qua hoàn toàn `PENDING` và `CONFIRMED`).
  5. Tính các chỉ số bằng số nguyên (`long`/`int`, không dùng `double`/`float`):
     - `completedCount`: số buổi `COMPLETED`.
     - `cancelledCount`: số buổi `CANCELLED`.
     - `totalRevenue` (`long` VND): tổng `paidAmount` của các buổi `COMPLETED`.
     - `cancelRate` (`int`, `%`):
       - Gọi `total = completedCount + cancelledCount`.
       - Nếu `total == 0` → `cancelRate = 0`.
       - Ngược lại: `cancelRate = (int) ((cancelledCount * 200L + total) / (2L * total))` — tương đương `cancelledCount * 100 / (completedCount + cancelledCount)` làm tròn **half-up** (`0,5` làm tròn lên).
- **Đầu ra (`200 OK`):**
  ```json
  {
    "from": "2026-12-01",
    "to": "2026-12-31",
    "completedCount": 6,
    "cancelledCount": 3,
    "totalRevenue": 2470000,
    "cancelRate": 33
  }
  ```
- **Bảng mã lỗi:**

| Mã HTTP | Điều kiện kích hoạt | Ví dụ phản hồi |
|---|---|---|
| `400` | Thiếu `from` hoặc `to` | `{"error": "from must be a valid YYYY-MM-DD date"}` |
| `400` | `from` hoặc `to` sai định dạng / không phải ngày lịch hợp lệ | `{"error": "to is not a valid calendar date"}` |
| `400` | `from > to` | `{"error": "from must be on or before to"}` |
| `404` / `409` | Không áp dụng cho endpoint báo cáo | — |

- **Trường hợp biên:**
  - `from == to` (đúng 1 ngày, kiểm tra bao gồm cả hai đầu mút `from` và `to`).
  - Khoảng ngày chỉ có buổi `PENDING`/`CONFIRMED` hoặc không có buổi nào (VD `2026-12-28` đến `2026-12-31`) → `completedCount = 0`, `cancelledCount = 0`, `totalRevenue = 0`, `cancelRate = 0`.
  - Tỷ lệ huỷ rơi đúng mốc `,5`: `1` huỷ / `7` hoàn thành → `100 / 8 = 12,5%` → làm tròn half-up thành **`13`** (`13%`).
  - Doanh thu chỉ cộng `paidAmount` của buổi `COMPLETED` (không cộng `price`/`extensionFee` của buổi `PENDING`/`CONFIRMED`/`CANCELLED`).

### 4.4. Giao diện mục 4.3
- Trên mỗi buổi `CONFIRMED` hiển thị thao tác **Hoàn thành** mở form nhập:
  - `pointsToUse` (số điểm muốn dùng, gợi ý số điểm hiện có của học viên và mức tối đa 30%).
  - `actualHours` (ô tùy chọn nhập số giờ thực học `1..hours`, bỏ trống mặc định bằng `hours`).
- Sau khi hoàn thành thành công: **tải lại cả danh sách buổi (`fetchSessions`) lẫn danh sách học viên (`fetchStudents`)** để số điểm mới của học viên được cập nhật tức thì trên giao diện (kể cả trong dropdown/bảng học viên).
- Thêm khu vực **Báo cáo** gồm 2 ô chọn ngày `from`, `to` và nút xem báo cáo, hiển thị: số buổi hoàn thành, số buổi huỷ, doanh thu (VND) và tỷ lệ huỷ (`%`).

### 4.5. Phạm vi KHÔNG làm (mục 4.3)
- Không xuất CSV/PDF, không vẽ biểu đồ, không tách báo cáo theo từng gia sư/môn học, không thêm giao dịch thanh toán thật.

---

## 5. Quy tắc tự quyết – Buổi học bị rút ngắn do gia sư (mục 4.3)

### 5.1. Câu hỏi
Gia sư dạy ít hơn số giờ đã đặt (VD `#1` đặt `09:00–11:00` nhưng gia sư về lúc `10:00`) thì học viên trả bao nhiêu, điểm thưởng tính thế nào, nhân viên nhập thông tin này ở đâu?

### 5.2. Quyết định
Khi hoàn thành buổi học (`POST /api/sessions/{id}/complete`), nhân viên nhập thêm trường tùy chọn `actualHours`:
- Là số nguyên thỏa `1 <= actualHours <= hours` hiện tại của buổi; nếu không nhập (`null`/bỏ trống) thì mặc định bằng `hours` của buổi; nếu nhập sai kiểu hoặc ngoài khoảng `[1, hours]` → trả lỗi `400 Bad Request`.
- Số giờ thiếu: `missingHours = hours - actualHours`.
- Tiền giảm: `tiền giảm = missingHours × giá giờ gia sư` (`(long) missingHours * tutor.hourlyRate`).
- Tổng tiền sau điều chỉnh: `tổng tiền = price + extensionFee - tiền giảm`.
- Sau đó trần `30%` điểm (`maxPoints = (tổng tiền × 30) / 100.000`), `paidAmount = tổng tiền - pointsToUse × 1.000`, `pointsEarned = paidAmount / 10.000` được tính như bình thường trên tổng tiền đã giảm.

### 5.3. Lưu trữ, API và Giao diện
- **Cơ sở dữ liệu:** Lưu vào cột `actual_hours` (kiểu `INT`, nullable) trên bảng `sessions` (tự tạo nhờ `ddl-auto=update`).
- **API:** Nhận trường tùy chọn `actualHours` trong payload `POST /api/sessions/{id}/complete` và trả `actualHours` trong đối tượng `session` của phản hồi.
- **Giao diện:** Nhân viên nhập tại ô **`actualHours`** (Số giờ thực học) trong form **Hoàn thành** của buổi học trên giao diện web.

### 5.4. Lý do
Học viên chỉ phải trả cho số giờ thực học; dùng giá giờ gốc của gia sư để tính tiền giảm giúp công thức đơn giản, minh bạch và luôn đảm bảo tổng tiền không âm (`price + extensionFee >= hours × hourlyRate >= missingHours × hourlyRate`).

### 5.5. Ca kiểm
1. **Ca rút ngắn giờ (`#1`):** Buổi `#1` (gia sư `#1` giá giờ `200.000`, `hours = 2`, `price = 400.000`, `extensionFee = 0`, trạng thái `CONFIRMED`, ngày `2026-12-23 == TODAY`), nhập `actualHours = 1`, `pointsToUse = 0`:
   - `missingHours = 2 - 1 = 1`, tiền giảm = `200.000`
   - Tổng tiền = `400.000 + 0 - 200.000 = 200.000`
   - Trần 30% điểm: `maxPoints = (200.000 × 30) / 100.000 = 60` điểm
   - `paidAmount = 200.000`, `pointsEarned = 20`
   - Học viên `#1` (đang có `120` điểm) sau hoàn thành còn `140` điểm; `session.actualHours = 1`.
2. **Ca không nhập `actualHours` (mặc định giữ nguyên hành vi đề):** Gọi hoàn thành không truyền `actualHours` (VD `#10` `price = 500.000`, `extensionFee = 0`, `pointsToUse = 40`) → `missingHours = 0`, tổng tiền đúng bằng `price + extensionFee = 500.000`, `paidAmount = 460.000`, `pointsEarned = 46`, học viên `#2` còn `46` điểm (không thay đổi hành vi mặc định của đề).

---

## 6. Phạm vi KHÔNG làm (toàn hệ thống)

Các tính năng sau nằm ngoài phạm vi đề bài và **không** cài đặt:
- Đăng nhập, đăng xuất, xác thực người dùng.
- Phân quyền (vai trò quản trị / gia sư / học viên).
- Thêm, sửa hoặc xoá gia sư và học viên.
- Huỷ buổi học (chuyển sang `CANCELLED`).
- Đổi giờ hoặc đổi ngày của buổi học đã đặt.
- Phân trang danh sách buổi học.
- Thanh toán thật / tích hợp cổng thanh toán.
