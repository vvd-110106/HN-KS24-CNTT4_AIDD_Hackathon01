# Kế hoạch triển khai `tutorhub-sessions` (PLAN.md)

> **Dành cho tác nhân triển khai (agentic workers):** Bắt buộc tuân thủ các skill Superpowers (`test-driven-development`, `systematic-debugging`, `verification-before-completion`, `requesting-code-review`) và làm trực tiếp trên nhánh `main` (bỏ qua bước tạo worktree/nhánh riêng theo quy ước dự án). Dùng cú pháp hộp kiểm (`- [ ]`) để theo dõi từng bước.

**Mục tiêu:** Cài đặt đầy đủ, có kiểm thử tự động và bằng chứng chạy thật cho các mục 4.1 (sắp xếp, lọc học viên, xác nhận buổi), 4.2 (thêm giờ và lịch sử), 4.3 (hoàn thành buổi, điểm thưởng, quy tắc tự quyết `actualHours` và báo cáo), 4.4 (phản biện `sample-agent.diff`) và 4.5 (điền `submission.md`, kiểm soát Git).

**Kiến trúc:** Mở rộng ứng dụng Spring Boot 3 phân tầng (`controller → service → repository → model`) và React/Vite hiện có. Toàn bộ nghiệp vụ giữ tại `SessionService` (dùng `@Transactional` cho thao tác nhiều bảng, `long` VND, `getToday()`), bổ sung entity `SessionExtension` (`session_extensions`) và cột `actual_hours` tự tái tạo qua `spring.jpa.hibernate.ddl-auto=update`.

**Tech Stack:** Java 17, Spring Boot 3.3.5, Spring Data JPA, MySQL 8, JUnit 5 + Mockito/MockMvc, React 18, Vite 5.

**Đặc tả & Quy ước:** [docs/SPEC.md](SPEC.md) và [AGENTS.md](../AGENTS.md).

---

## Ràng buộc toàn cục (Global Constraints)

- Làm việc trực tiếp trên nhánh `main`; không tạo worktree/nhánh mới; không force push; commit tiếng Việt không dấu dạng `<loai>: <viec da lam>`.
- Không sửa `sample-agent.diff`, `tutorhub-sessions/database/init.sql`, `.env`, `CorsConfig.java` hay giá trị `TUTORHUB_TODAY`.
- Cấm `LocalDate.now()` trong `backend/src/main`; mọi ngày hiện tại đọc từ `SessionService.getToday()`; mọi test chỉ định `tutorhub.today` tường minh.
- Cấm `double`/`float`/`Double`/`Float` trong tầng service; tiền dùng `long` VND, tỷ lệ dùng số nguyên làm tròn half-up.
- Cấm hard-code ID, ngày, giờ, số tiền mẫu trong `backend/src/main`.
- Thứ tự kiểm lỗi bắt buộc `400 -> 404 -> 409`, trả JSON `{"error": "..."}`.
- Trước mọi commit phải chạy `git status` xác nhận không có `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`.
- Sau mỗi bước có chạy kiểm thử thật (`./gradlew test` + `curl` và/hoặc `npm run build`) rồi mới commit.

---

## Trọng tâm rà soát (Review Focus)

1. **Tham số đường dẫn/query sai kiểu hoặc không dương** (`studentId=abc`, `studentId=0`, `id=abc`, `id=-1`) → phải trả `400` với `{"error":"..."}`, không rơi về lỗi mặc định Spring hay `500` *(ghim test ở B1, B2, B3)*.
2. **Thứ tự ưu tiên lỗi `400 -> 404 -> 409`** khi đồng thời có nhiều lỗi (VD `status=INVALID&studentId=999` phải trả `400`; `extraHours=3` cho `id=999` phải trả `400`; `actualHours=99` cho buổi `PENDING` phải trả `400`) *(ghim test ở B2, B5, B7)*.
3. **Chống tràn giờ qua `00:00` và chống đếm trùng giờ tuần khi thêm giờ**: dùng phép cộng số nguyên `startTime.getHour() + newHours <= 21` (không dùng `LocalTime.plusHours`), và truyền `ignoredSessionId = session.getId()` vào `bookedHoursInWeek` *(ghim test ở B5)*.
4. **Hoàn thành buổi với body rỗng / bỏ trống `actualHours` hoặc `pointsToUse`**: không ném `NullPointerException` hay `400`; hành vi mặc định giữ đúng `pointsToUse = 0` và tổng tiền đúng bằng `price + extensionFee` *(ghim test ở B7)*.
5. **Báo cáo không chia cho `0` và bỏ qua `PENDING`/`CONFIRMED`**: khoảng ngày rỗng hoặc chỉ có `PENDING`/`CONFIRMED` phải trả `completedCount=0, cancelledCount=0, totalRevenue=0, cancelRate=0`, đồng thời kiểm tra làm tròn half-up `1/8 = 12,5% → 13%` *(ghim test ở B8)*.

---

## Bản đồ tệp dự kiến (File Structure)

**Backend (`tutorhub-sessions/backend/src/`):**
- Sửa: `main/java/com/tutorhub/exception/GlobalExceptionHandler.java` (thêm bắt `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`).
- Sửa: `main/java/com/tutorhub/repository/TutoringSessionRepository.java` (đổi thứ tự sắp xếp sang `SessionDateDescStartTimeAscIdAsc`, thêm truy vấn báo cáo theo `sessionDate` trong khoảng `[from, to]`).
- Tạo: `main/java/com/tutorhub/model/SessionExtension.java` (entity bảng `session_extensions`).
- Tạo: `main/java/com/tutorhub/repository/SessionExtensionRepository.java` (truy vấn lịch sử thêm giờ theo `sessionId` tăng dần `id`).
- Sửa: `main/java/com/tutorhub/model/TutoringSession.java` (thêm trường `actualHours` ánh xạ cột `actual_hours` nullable).
- Tạo: `main/java/com/tutorhub/dto/ExtendSessionRequest.java`, `SessionExtensionResponse.java`, `ExtendSessionResponse.java`, `CompleteSessionRequest.java`, `CompleteSessionResponse.java`, `ReportSummaryResponse.java`.
- Sửa: `main/java/com/tutorhub/service/SessionService.java` (lọc `studentId`, `confirmSession`, `extendSession`, `listSessionExtensions`, `completeSession`, `getReportSummary`).
- Sửa: `main/java/com/tutorhub/controller/SessionController.java` (thêm query `studentId`, các endpoint `confirm`, `extend`, `extensions`, `complete`).
- Tạo: `main/java/com/tutorhub/controller/ReportController.java` (`GET /api/reports/summary`).
- Tạo (Test): `test/java/com/tutorhub/service/SessionServiceTest.java`, `test/java/com/tutorhub/controller/SessionControllerTest.java` (hoặc tách gọn theo mục 4.1/4.2/4.3).

**Frontend (`tutorhub-sessions/frontend/src/`):**
- Sửa: `api/sessionsApi.js` (thêm `studentId` cho `fetchSessions`; thêm `confirmSession`, `extendSession`, `fetchSessionExtensions`, `completeSession`, `fetchReportSummary`).
- Sửa: `App.jsx` và `styles.css` (bộ lọc học viên, nút Xác nhận, thao tác Thêm giờ & xem Lịch sử, form Hoàn thành có `pointsToUse` + `actualHours` kèm tải lại `students`, khu vực Báo cáo).

**Tài liệu:**
- Cập nhật cuối kỳ: `submission.md`.

---

## Các bước thực hiện chi tiết (B1 – B11)

### B1: Sửa sắp xếp danh sách buổi học và chuẩn hoá xử lý lỗi tham số

**Tệp:**
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/repository/TutoringSessionRepository.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/service/SessionService.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/exception/GlobalExceptionHandler.java`
- Test: `tutorhub-sessions/backend/src/test/java/com/tutorhub/service/SessionServiceTest.java`

**Interfaces:**
- Produces: `TutoringSessionRepository.findAllByOrderBySessionDateDescStartTimeAscIdAsc()`, `GlobalExceptionHandler.handleTypeMismatch(...)` và `handleMissingParam(...)` trả `400 {"error":"..."}`.

- [ ] **Bước 1:** Viết unit test kiểm tra `listSessions(null)` gọi `findAllByOrderBySessionDateDescStartTimeAscIdAsc()` và test MockMvc kiểm tra lỗi `MethodArgumentTypeMismatchException` trả `400 {"error":"..."}`.
- [ ] **Bước 2:** Chạy `./gradlew test` trong `tutorhub-sessions/backend/` → xác nhận FAIL đúng kỳ vọng.
- [ ] **Bước 3:** Đổi tên phương thức trong `TutoringSessionRepository` và lời gọi trong `SessionService.listSessions` sang `findAllByOrderBySessionDateDescStartTimeAscIdAsc()`; thêm handler bắt `MethodArgumentTypeMismatchException` và `MissingServletRequestParameterException` trong `GlobalExceptionHandler`.
- [ ] **Bước 4:** Chạy `./gradlew test` → xác nhận PASS.
- [ ] **Bước 5 – Cách kiểm (chạy thật):**
  Khởi động backend (`./gradlew bootRun` trong `tutorhub-sessions/backend/`), chạy:
  ```shell
  curl -s http://localhost:8080/api/sessions
  ```
  **Kết quả mong đợi:** Các buổi ngày `2026-12-23` xuất hiện theo đúng thứ tự **`#1` (`09:00`), `#3` (`09:00`), `#2` (`18:00`)**; ngày `2026-12-24` ra `#21` (`10:00`), `#4` (`14:00`), `#6` (`19:00`); ngày `2026-12-21` ra `#11` (`16:00`), `#22` (`19:00`).
- [ ] **Bước 6:** Kiểm tra `git status` sạch tệp rác, commit trên `main`: `fix: sua thu tu sap xep danh sach buoi hoc`.

---

### B2: Lọc danh sách buổi học theo `studentId` (dùng chung với `status`)

**Tệp:**
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/service/SessionService.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/controller/SessionController.java`
- Test: `tutorhub-sessions/backend/src/test/java/com/tutorhub/service/SessionServiceTest.java`

**Interfaces:**
- Consumes: `TutoringSessionRepository.findAllByOrderBySessionDateDescStartTimeAscIdAsc()`, `StudentRepository.existsById(Long)`.
- Produces: `SessionService.listSessions(String statusFilter, String rawStudentId)` và `GET /api/sessions?status=...&studentId=...`.

- [ ] **Bước 1:** Viết test cho các trường hợp: lọc theo `studentId` hợp lệ giữ nguyên thứ tự `sessionDate DESC, startTime ASC, id ASC`; lọc kết hợp `status` + `studentId`; `studentId` là `"abc"`, `"0"`, `"-1"`, `"1.5"` → `400`; `studentId` không tồn tại → `404`; `status=BAD&studentId=999` → ưu tiên `400`.
- [ ] **Bước 2:** Chạy `./gradlew test` → xác nhận FAIL.
- [ ] **Bước 3:** Cập nhật `SessionController.listSessions(@RequestParam(required = false) String status, @RequestParam(required = false) String studentId)` và `SessionService.listSessions(String statusFilter, String rawStudentId)` theo thứ tự kiểm `400 (status, studentId format/positive) -> 404 (student exists) -> lọc giữ nguyên thứ tự`.
- [ ] **Bước 4:** Chạy `./gradlew test` → xác nhận PASS.
- [ ] **Bước 5 – Cách kiểm (chạy thật):**
  ```shell
  curl -s "http://localhost:8080/api/sessions?studentId=3"
  curl -s "http://localhost:8080/api/sessions?studentId=3&status=PENDING"
  curl -i "http://localhost:8080/api/sessions?studentId=abc"
  curl -i "http://localhost:8080/api/sessions?studentId=0"
  curl -i "http://localhost:8080/api/sessions?studentId=999"
  ```
  **Kết quả mong đợi:**
  - `studentId=3` → `200`, đúng 5 buổi theo thứ tự `#7, #3, #11, #19, #15`.
  - `studentId=3&status=PENDING` → `200`, đúng 3 buổi `#7, #3, #19`.
  - `studentId=abc` và `studentId=0` → `400 {"error":"..."}`.
  - `studentId=999` → `404 {"error":"..."}`.
- [ ] **Bước 6:** Kiểm tra `git status`, commit trên `main`: `feat: them bo loc buoi hoc theo hoc vien`.

---

### B3: API xác nhận buổi học (`POST /api/sessions/{id}/confirm`)

**Tệp:**
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/service/SessionService.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/controller/SessionController.java`
- Test: `tutorhub-sessions/backend/src/test/java/com/tutorhub/service/SessionServiceTest.java`

**Interfaces:**
- Consumes: `SessionService.getToday()`, `TutoringSessionRepository.findById(Long)`.
- Produces: `SessionService.confirmSession(Long sessionId)` và `POST /api/sessions/{id}/confirm` trả `200 {"session": ...}`.

- [ ] **Bước 1:** Viết test cho `confirmSession`: `id <= 0` → `400`; không tồn tại → `404`; trạng thái `CONFIRMED`/`COMPLETED`/`CANCELLED` → `409`; `sessionDate < TODAY` → `409`; `sessionDate == TODAY` và `PENDING` → `200`, trạng thái đổi thành `CONFIRMED`.
- [ ] **Bước 2:** Chạy `./gradlew test` → xác nhận FAIL.
- [ ] **Bước 3:** Cài đặt `SessionService.confirmSession(Long sessionId)` và endpoint `@PostMapping("/{id}/confirm")` trong `SessionController` (kiểm `id <= 0` → `400`, không tìm thấy → `404`, sai trạng thái / `sessionDate.isBefore(getToday())` → `409`).
- [ ] **Bước 4:** Chạy `./gradlew test` → xác nhận PASS.
- [ ] **Bước 5 – Cách kiểm (chạy thật):**
  ```shell
  curl -i -X POST http://localhost:8080/api/sessions/2/confirm
  curl -i -X POST http://localhost:8080/api/sessions/19/confirm
  curl -i -X POST http://localhost:8080/api/sessions/1/confirm
  curl -i -X POST http://localhost:8080/api/sessions/999/confirm
  curl -i -X POST http://localhost:8080/api/sessions/abc/confirm
  ```
  **Kết quả mong đợi:**
  - `#2` (`2026-12-23`, `PENDING`) → `200` với `status: "CONFIRMED"`.
  - `#19` (`2026-12-20`, quá khứ) → `409 {"error":"..."}`.
  - `#1` (đã `CONFIRMED`) → `409 {"error":"..."}`.
  - `#999` → `404 {"error":"..."}`.
  - `abc` → `400 {"error":"..."}`.
- [ ] **Bước 6:** Kiểm tra `git status`, commit trên `main`: `feat: them api xac nhan buoi hoc`.

---

### B4: Giao diện (UI) cho mục 4.1

**Tệp:**
- Sửa: `tutorhub-sessions/frontend/src/api/sessionsApi.js`
- Sửa: `tutorhub-sessions/frontend/src/App.jsx`
- Sửa: `tutorhub-sessions/frontend/src/styles.css`

**Interfaces:**
- Consumes: `GET /api/sessions?status=&studentId=`, `POST /api/sessions/{id}/confirm`.
- Produces: `fetchSessions({ status, studentId })`, `confirmSession(id)` trong `sessionsApi.js`.

- [ ] **Bước 1:** Cập nhật `sessionsApi.js` bổ sung tham số `studentId` cho `fetchSessions` và thêm hàm `confirmSession(id)`.
- [ ] **Bước 2:** Cập nhật `App.jsx`: thêm state `filters = { status: "", studentId: "" }`, dropdown chọn học viên (hiển thị kèm điểm và hạn mức), cột thao tác với nút **Xác nhận** cho buổi `PENDING`, hiển thị banner thành công/lỗi và gọi lại `refreshList()`.
- [ ] **Bước 3 – Cách kiểm:**
  ```shell
  cd tutorhub-sessions/frontend
  npm run build
  ```
  **Kết quả mong đợi:** `npm run build` thoát mã `0`, không lỗi biên dịch; kiểm tra giao diện tại `http://localhost:5173` thấy ngày `2026-12-23` sắp theo `#1, #3, #2`, lọc học viên kết hợp trạng thái chạy đúng, bấm Xác nhận cập nhật trạng thái và báo lỗi rõ khi xác nhận buổi quá khứ `#19`.
- [ ] **Bước 4:** Kiểm tra `git status`, commit trên `main`: `feat: cap nhat giao dien loc hoc vien va xac nhan buoi`.

---

### B5: Bảng lịch sử thêm giờ và API thêm giờ / xem lịch sử

**Tệp:**
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/model/SessionExtension.java`
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/repository/SessionExtensionRepository.java`
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/dto/ExtendSessionRequest.java`
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/dto/SessionExtensionResponse.java`
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/dto/ExtendSessionResponse.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/service/SessionService.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/controller/SessionController.java`
- Test: `tutorhub-sessions/backend/src/test/java/com/tutorhub/service/SessionServiceTest.java`

**Interfaces:**
- Consumes: `SessionService.bookedHoursInWeek(studentId, date, ignoredSessionId)`, `SessionService.getToday()`.
- Produces:
  - Entity `SessionExtension` (bảng `session_extensions`).
  - `POST /api/sessions/{id}/extend` → `200 { session, fee, history }`.
  - `GET /api/sessions/{id}/extensions` → `200 { sessionId, extensions }`.

- [ ] **Bước 1:** Viết unit test đầy đủ cho `extendSession` và `listSessionExtensions`:
  - Giờ thêm trước `18:00` (`100%`), vắt qua `18:00` (`#8`: `15:00` + `2h` đang kết thúc `17:00`, thêm `2h` → `fee = 450000`, `hours = 4` > 3), từ `18:00` trở đi (`150%`), kết thúc đúng `21:00` được phép (`#6`).
  - Lỗi `400`: `id <= 0`, `extraHours` là `null`/`0`/`-1`/`3`.
  - Lỗi `404`: buổi không tồn tại (cả `extend` và `extensions`).
  - Lỗi `409`: vượt `21:00` (`#20` thêm `1` giờ; kiểm bằng số nguyên không dùng `LocalTime.plusHours`), vượt hạn mức tuần (HV 1 thêm `1` giờ cho `#5`; kiểm loại trừ chính buổi qua `ignoredSessionId` và bỏ qua `CANCELLED`/tuần khác), đã thêm đủ `2` lần (`#7`), buổi quá khứ (`sessionDate < TODAY`), buổi `COMPLETED`/`CANCELLED`.
  - Biên thành công: buổi hôm nay (`sessionDate == TODAY`) và chạm đúng hạn mức tuần.
- [ ] **Bước 2:** Chạy `./gradlew test` → xác nhận FAIL.
- [ ] **Bước 3:** Tạo entity `SessionExtension` (`session_extensions`), `SessionExtensionRepository`, 3 DTO, cài đặt `@Transactional extendSession(...)` và `listSessionExtensions(...)` trong `SessionService` (tính phí bằng `long`, không `double`/`float`) và thêm 2 endpoint trong `SessionController`.
- [ ] **Bước 4:** Chạy `./gradlew test` → xác nhận PASS.
- [ ] **Bước 5 – Cách kiểm (chạy thật):**
  1. Dừng backend, nạp lại `init.sql`, bật lại backend; kiểm tra MySQL `SHOW TABLES;` có `session_extensions`.
  2. Chạy các lệnh `curl`:
     ```shell
     curl -i -X POST http://localhost:8080/api/sessions/8/extend -H "Content-Type: application/json" -d '{"extraHours":2}'
     curl -i -X POST http://localhost:8080/api/sessions/4/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
     curl -i -X POST http://localhost:8080/api/sessions/6/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
     curl -i -X POST http://localhost:8080/api/sessions/20/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
     curl -i -X POST http://localhost:8080/api/sessions/5/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
     curl -i -X POST http://localhost:8080/api/sessions/7/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
     curl -i -X POST http://localhost:8080/api/sessions/19/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
     curl -i -X POST http://localhost:8080/api/sessions/8/extend -H "Content-Type: application/json" -d '{"extraHours":3}'
     curl -s http://localhost:8080/api/sessions/8/extensions
     ```
  **Kết quả mong đợi:**
  - `#8` thêm `2` giờ → `200`, `fee: 450000`, `hours: 4`, `endTime: "19:00"`, `extensionCount: 1`, `history` có 1 bản ghi (`17:00` → `19:00`).
  - `#4` thêm `1` giờ → `200`, `fee: 160000`.
  - `#6` thêm `1` giờ → `200`, `fee: 330000`, `endTime: "21:00"`.
  - `#20` thêm `1` giờ → `409`.
  - `#5` (HV 1) thêm `1` giờ → `409`.
  - `#7` thêm lần 3 → `409`.
  - `#19` buổi đã qua → `409`.
  - `extraHours: 3` → `400`.
  - `GET /api/sessions/8/extensions` → `200` chứa bản ghi vừa lưu.
- [ ] **Bước 6:** Kiểm tra `git status`, commit trên `main`: `feat: them bang lich su va api them gio hoc`.

---

### B6: Giao diện (UI) thêm giờ và xem lịch sử thêm giờ

**Tệp:**
- Sửa: `tutorhub-sessions/frontend/src/api/sessionsApi.js`
- Sửa: `tutorhub-sessions/frontend/src/App.jsx`
- Sửa: `tutorhub-sessions/frontend/src/styles.css`

**Interfaces:**
- Consumes: `POST /api/sessions/{id}/extend`, `GET /api/sessions/{id}/extensions`.
- Produces: `extendSession(id, extraHours)`, `fetchSessionExtensions(id)` trong `sessionsApi.js`.

- [ ] **Bước 1:** Thêm `extendSession` và `fetchSessionExtensions` vào `sessionsApi.js`.
- [ ] **Bước 2:** Cập nhật `App.jsx`: thêm thao tác **Thêm giờ** (chọn `+1 giờ` / `+2 giờ`) cho buổi `PENDING`/`CONFIRMED`, cập nhật bảng và thông báo phí thêm giờ trên banner; thêm nút **Lịch sử** mở khung hiển thị chi tiết danh sách các lần thêm giờ của buổi (`oldEndTime → newEndTime`, `extraHours`, `fee`, `createdDate`).
- [ ] **Bước 3 – Cách kiểm:**
  ```shell
  cd tutorhub-sessions/frontend
  npm run build
  ```
  **Kết quả mong đợi:** `npm run build` thoát mã `0`; trên giao diện thêm giờ thành công cập nhật giờ kết thúc/tiền và xem được lịch sử, thao tác sai (như `#20` hay `#7`) hiện banner lỗi rõ ràng.
- [ ] **Bước 4:** Kiểm tra `git status`, commit trên `main`: `feat: them giao dien them gio va lich su`.

---

### B7: API hoàn thành buổi học, điểm thưởng và `actualHours`

**Tệp:**
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/model/TutoringSession.java` (thêm `actualHours` ánh xạ `actual_hours` nullable)
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/dto/CompleteSessionRequest.java`
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/dto/CompleteSessionResponse.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/service/SessionService.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/controller/SessionController.java`
- Test: `tutorhub-sessions/backend/src/test/java/com/tutorhub/service/SessionServiceTest.java`

**Interfaces:**
- Consumes: `SessionService.getToday()`, `StudentRepository.save(Student)`, `TutoringSessionRepository.save(TutoringSession)`.
- Produces: `TutoringSession.actualHours` (cột `actual_hours`), `POST /api/sessions/{id}/complete` → `200 { session, studentPoints, totalAmount, maxPoints }`.

- [ ] **Bước 1:** Viết unit test đầy đủ cho `completeSession`:
  - `#10` (`price=500000`, HV 2 có `40` điểm) dùng `40` điểm, không nhập `actualHours` → `paidAmount=460000`, `pointsEarned=46`, `studentPoints=46`, `completedDate=TODAY`, `actualHours=2`.
  - `#1` (`price=400000`, gia sư `200000`/h, `hours=2`, HV 1 có `120` điểm, `sessionDate == TODAY`) với `actualHours=1`, `pointsToUse=0` → `totalAmount=200000`, `maxPoints=60`, `paidAmount=200000`, `pointsEarned=20`, `studentPoints=140`, `actualHours=1`.
  - Hoàn thành với body `null` / `{}` (không nhập `pointsToUse` và `actualHours`) → tính đúng trên `price + extensionFee`.
  - Dùng đúng `maxPoints` (trần 30%) → `200`.
  - Lỗi `400`: `id <= 0`, `pointsToUse < 0`, `actualHours <= 0`, `actualHours > session.hours`.
  - Lỗi `404`: buổi không tồn tại.
  - Lỗi `409`: trạng thái không phải `CONFIRMED` (`PENDING`, `COMPLETED`, `CANCELLED`), `sessionDate > TODAY`, `pointsToUse > maxPoints`, `pointsToUse > student.points`; kiểm tra sau khi `COMPLETED`, gọi lại `confirmSession`/`extendSession`/`completeSession` đều ném `409`.
- [ ] **Bước 2:** Chạy `./gradlew test` → xác nhận FAIL.
- [ ] **Bước 3:** Thêm cột `actual_hours` vào `TutoringSession`, tạo DTO `CompleteSessionRequest` và `CompleteSessionResponse`, cài đặt `@Transactional completeSession(...)` trong `SessionService` (dùng `long`, không `double`/`float`), thêm `@PostMapping("/{id}/complete")` trong `SessionController` (chấp nhận `@RequestBody(required = false)`).
- [ ] **Bước 4:** Chạy `./gradlew test` → xác nhận PASS.
- [ ] **Bước 5 – Cách kiểm (chạy thật):**
  1. Nạp lại `init.sql`, khởi động lại backend; kiểm tra MySQL `DESCRIBE sessions;` có cột `actual_hours` (`int`, `YES`).
  2. Chạy các lệnh `curl`:
     ```shell
     curl -i -X POST http://localhost:8080/api/sessions/10/complete -H "Content-Type: application/json" -d '{"pointsToUse":40}'
     curl -i -X POST http://localhost:8080/api/sessions/1/complete -H "Content-Type: application/json" -d '{"pointsToUse":0,"actualHours":1}'
     curl -i -X POST http://localhost:8080/api/sessions/5/complete -H "Content-Type: application/json" -d '{"pointsToUse":0}'
     curl -i -X POST http://localhost:8080/api/sessions/10/extend -H "Content-Type: application/json" -d '{"extraHours":1}'
     curl -i -X POST http://localhost:8080/api/sessions/10/confirm
     ```
  **Kết quả mong đợi:**
  - `#10` dùng `40` điểm → `200`, `paidAmount: 460000`, `pointsEarned: 46`, `studentPoints: 46`.
  - `#1` với `actualHours: 1`, `pointsToUse: 0` → `200`, `totalAmount: 200000`, `maxPoints: 60`, `paidAmount: 200000`, `pointsEarned: 20`, `studentPoints: 140`, `actualHours: 1`.
  - `#5` (`2026-12-26 > TODAY`) → `409`.
  - `#10` sau khi `COMPLETED` gọi `extend` và `confirm` → `409`.
- [ ] **Bước 6:** Kiểm tra `git status`, commit trên `main`: `feat: them api hoan thanh buoi va tinh diem thuong`.

---

### B8: API báo cáo tổng hợp (`GET /api/reports/summary`)

**Tệp:**
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/dto/ReportSummaryResponse.java`
- Tạo: `tutorhub-sessions/backend/src/main/java/com/tutorhub/controller/ReportController.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/repository/TutoringSessionRepository.java`
- Sửa: `tutorhub-sessions/backend/src/main/java/com/tutorhub/service/SessionService.java`
- Test: `tutorhub-sessions/backend/src/test/java/com/tutorhub/service/SessionServiceTest.java`

**Interfaces:**
- Consumes: `SessionService.parseStrictDate(String, String)`, `TutoringSessionRepository.findBySessionDateBetween(LocalDate, LocalDate)`.
- Produces: `SessionService.getReportSummary(String rawFrom, String rawTo)` và `GET /api/reports/summary?from=YYYY-MM-DD&to=YYYY-MM-DD`.

- [ ] **Bước 1:** Viết unit test cho `getReportSummary`:
  - Làm tròn half-up: `1` huỷ / `7` hoàn thành → `cancelRate = 13` (`12,5%` làm tròn lên).
  - Không có buổi `COMPLETED`/`CANCELLED` (rỗng hoặc chỉ có `PENDING`/`CONFIRMED`) → `completedCount=0, cancelledCount=0, totalRevenue=0, cancelRate=0`.
  - Bao gồm cả hai đầu mút `from` và `to` (kể cả `from == to`).
  - Doanh thu cộng đúng `paidAmount` của buổi `COMPLETED`, bỏ qua `PENDING`/`CONFIRMED`/`CANCELLED`.
  - Lỗi `400`: thiếu `from`/`to`, định dạng sai, ngày không có thật (`2026-02-30`), `from > to`.
- [ ] **Bước 2:** Chạy `./gradlew test` → xác nhận FAIL.
- [ ] **Bước 3:** Thêm `findBySessionDateBetween(LocalDate from, LocalDate to)` trong `TutoringSessionRepository`, tạo `ReportSummaryResponse` và `ReportController`, cài đặt `getReportSummary` trong `SessionService` (dùng công thức số nguyên `(cancelled * 200L + total) / (2L * total)` không dùng `double`/`float`).
- [ ] **Bước 4:** Chạy `./gradlew test` → xác nhận PASS.
- [ ] **Bước 5 – Cách kiểm (chạy thật):**
  ```shell
  # Tren DB goc:
  curl -s "http://localhost:8080/api/reports/summary?from=2026-12-01&to=2026-12-31"
  curl -s "http://localhost:8080/api/reports/summary?from=2026-12-28&to=2026-12-31"
  curl -i "http://localhost:8080/api/reports/summary?from=2026-12-31&to=2026-12-01"
  curl -i "http://localhost:8080/api/reports/summary?from=2026-02-30&to=2026-12-31"
  # Kich ban 1 huy / 7 hoan thanh -> 13% (sau khi hoan thanh #10, #1 va xac nhan + hoan thanh #2):
  curl -s "http://localhost:8080/api/reports/summary?from=2026-12-18&to=2026-12-25"
  ```
  **Kết quả mong đợi:**
  - `2026-12-01..2026-12-31` (DB gốc) → `completedCount: 6, cancelledCount: 3, totalRevenue: 2470000, cancelRate: 33`.
  - `2026-12-28..2026-12-31` → `completedCount: 0, cancelledCount: 0, totalRevenue: 0, cancelRate: 0`.
  - `from > to` và `2026-02-30` → `400 {"error":"..."}`.
  - Kịch bản `1` huỷ / `7` hoàn thành (`2026-12-18..2026-12-25`) → `completedCount: 7, cancelledCount: 1, cancelRate: 13`.
- [ ] **Bước 6:** Kiểm tra `git status`, commit trên `main`: `feat: them api bao cao doanh thu va ty le huy`.

---

### B9: Giao diện (UI) hoàn thành buổi và báo cáo tổng hợp

**Tệp:**
- Sửa: `tutorhub-sessions/frontend/src/api/sessionsApi.js`
- Sửa: `tutorhub-sessions/frontend/src/App.jsx`
- Sửa: `tutorhub-sessions/frontend/src/styles.css`

**Interfaces:**
- Consumes: `POST /api/sessions/{id}/complete`, `GET /api/reports/summary`, `GET /api/students`.
- Produces: `completeSession(id, payload)`, `fetchReportSummary(from, to)` trong `sessionsApi.js`.

- [ ] **Bước 1:** Thêm `completeSession` và `fetchReportSummary` vào `sessionsApi.js`.
- [ ] **Bước 2:** Cập nhật `App.jsx`:
  - Thêm thao tác **Hoàn thành** trên buổi `CONFIRMED` với form gồm ô nhập `pointsToUse` và ô tùy chọn `actualHours` (nhãn rõ ràng, cho phép bỏ trống = toàn bộ giờ đã đặt).
  - Sau khi hoàn thành buổi thành công: **gọi tải lại cả `fetchSessions` lẫn `fetchStudents`** để điểm mới của học viên cập nhật ngay trên giao diện.
  - Thêm thẻ **Báo cáo** với 2 ô ngày `from`/`to`, nút **Xem báo cáo**, hiển thị số buổi hoàn thành, số buổi huỷ, tổng doanh thu và tỷ lệ huỷ (`%`).
- [ ] **Bước 3 – Cách kiểm:**
  ```shell
  cd tutorhub-sessions/frontend
  npm run build
  ```
  **Kết quả mong đợi:** `npm run build` thoát mã `0`; chạy trên trình duyệt hoàn thành buổi thấy điểm học viên tự cập nhật ngay không cần F5, nhập `actualHours` hoạt động đúng, xem báo cáo hiển thị chính xác cả ca hợp lệ lẫn báo lỗi khi `from > to`.
- [ ] **Bước 4:** Kiểm tra `git status`, commit trên `main`: `feat: them giao dien hoan thanh buoi va bao cao`.

---

### B10: Phản biện mã nguồn `sample-agent.diff` (mục 4.4)

**Tệp:**
- Chỉ đọc: `sample-agent.diff` (tuyệt đối không sửa).
- Ghi kết quả vào mục 5 của `submission.md` (ở bước B11 hoặc ghi ngay bước này).

- [ ] **Bước 1:** Đọc toàn bộ `sample-agent.diff`, đối chiếu từng thay đổi với `docs/SPEC.md` và dữ liệu mẫu trong `database/init.sql`.
- [ ] **Bước 2:** Xác định đầy đủ các lỗi (tối thiểu 3 lỗi cốt lõi), mỗi lỗi nêu rõ: đoạn mã lỗi cụ thể, hậu quả khi chạy thật kèm phép tính minh hoạ trên dữ liệu mẫu, và cách sửa đúng.
- [ ] **Bước 3 – Cách kiểm:**
  ```shell
  git diff sample-agent.diff
  ```
  **Kết quả mong đợi:** Output trống (không sửa `sample-agent.diff`), bảng phản biện ở mục 5 đủ 4 cột và số liệu khớp hoàn toàn với `init.sql`.

---

### B11: Thu thập bằng chứng chạy thật, hoàn thiện `submission.md` và kiểm tra Git cuối (mục 4.5)

**Tệp:**
- Sửa: `submission.md`

- [ ] **Bước 1:** Chạy kiểm tra quy ước `AGENTS.md`:
  - Không có `LocalDate.now()` trong `backend/src/main`.
  - Không có `double`/`float`/`Double`/`Float` trong `SessionService`.
  - Không có hard-code dữ liệu mẫu trong `backend/src/main`.
  - Nạp lại `init.sql`, khởi động lại backend, kiểm tra `SHOW TABLES` có `session_extensions` và `DESCRIBE sessions` có `actual_hours`.
- [ ] **Bước 2:** Chạy đầy đủ các ca kiểm thử thật bằng `curl` cho mục 4.1, 4.2, 4.3 (đủ tất cả các ca thành công và ca lỗi liệt kê trong mục 2, 3, 4 của `submission.md`), lưu nguyên lệnh và đầu ra thật.
- [ ] **Bước 3:** Chạy `./gradlew test` (hoặc `./gradlew build`) và `cd tutorhub-sessions/frontend && npm run build`.
- [ ] **Bước 4:** Điền đầy đủ 6 mục của `submission.md` (thông tin chung, đường dẫn tài liệu & mục "Quy tắc tự quyết", bằng chứng thật mục 4.1/4.2/4.3, bảng phản biện mục 4.4, kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status`, `npm run build` và nhận xét phạm vi sửa).
- [ ] **Bước 5 – Cách kiểm cuối cùng:**
  ```shell
  git status
  git ls-files | grep -E "\.env$|build/|\.gradle/|node_modules/"
  git diff --stat fbe7763 HEAD
  ```
  **Kết quả mong đợi:**
  - `git ls-files | grep ...` trống hoàn toàn.
  - Không sửa `sample-agent.diff`, `init.sql`, `.env`.
  - `./gradlew build` và `npm run build` đều thành công.
- [ ] **Bước 6:** Commit trên `main`: `docs: hoan thien phieu nop bai va bang chung chay that`, rồi `git push`.
