# Behavior Checklist — Phase 2 Initial Implementation

Use this checklist to verify that the behaviour of the application is unchanged after
Phase 3. Run every scenario in a fresh process (`java -jar target/todo.jar`) unless a
scenario says otherwise. IDs restart at `1` in every fresh process. All data is
in-memory and disappears when the process exits.

## Notation and common output

- `blank` means pressing Enter without typing anything (an empty input line).
- `EOF` means closing input (Ctrl+Z then Enter on Windows, Ctrl+D on Unix), or piping
  input that ends at that point.
- Before every menu choice the corresponding menu block below is printed. In the
  scenarios it is written as `[GUEST_MENU]` or `[USER_MENU]` so it is not repeated in
  every expected-output list. The exact blocks are:

```text
=== منوی مهمان ===
1) ثبت‌نام
2) ورود
0) خروج
انتخاب شما:
```

```text
=== منوی کاربر ===
1) ایجاد فهرست
2) مشاهده فهرست‌ها
3) حذف فهرست
4) افزودن کار
5) مشاهده کارهای فهرست
6) ویرایش کار
7) تغییر وضعیت کار
8) حذف کار
9) مشاهده کارهای عقب‌افتاده
10) خروج از حساب
0) خروج
انتخاب شما:
```

- After an operation finishes, the appropriate menu block is printed again. That
  repeated menu block is not listed in each scenario's expected lines.
- Unless stated otherwise, expected lines are the exact non-menu lines printed after
  the given inputs, in order.
- `TODAY` below means the current date on the machine running the application.

## Story 1 — Register

### 1.1 Successful registration trims the username and stays guest

Fresh process, `[GUEST_MENU]`.

| Step | Input |
|---|---|
| 1 | `1` |
| 2 | `  payam  ` |
| 3 | `secret123` |

Expected output lines:

```text
نام کاربری:
رمز عبور:
ثبت‌نام با موفقیت انجام شد.
```

Then `[GUEST_MENU]` is printed again (the user is still a guest).

### 1.2 Missing username or password

Fresh process, `[GUEST_MENU]`.

1. `1`, then blank username, then `secret123`.
   Expected: `نام کاربری:`, `رمز عبور:`, `وارد کردن نام کاربری و رمز عبور الزامی است.`
2. `1`, then `payam`, then blank password.
   Expected after the second `[GUEST_MENU]`: `نام کاربری:`, `رمز عبور:`,
   `وارد کردن نام کاربری و رمز عبور الزامی است.`

### 1.3 Duplicate username after trimming

Complete scenario 1.1 in the same process, then `[GUEST_MENU]`:

| Step | Input |
|---|---|
| 1 | `1` |
| 2 | `  payam  ` |
| 3 | `otherpass` |

Expected output lines:

```text
نام کاربری:
رمز عبور:
این نام کاربری قبلاً ثبت شده است.
```

### 1.4 Password shorter than 8 characters

Fresh process, `[GUEST_MENU]`.

| Step | Input |
|---|---|
| 1 | `1` |
| 2 | `ali` |
| 3 | `1234567` |

Expected output lines:

```text
نام کاربری:
رمز عبور:
رمز عبور باید دست‌کم ۸ نویسه باشد.
```

### 1.5 Only a salted hash is stored (automated check)

Not visible in console output. Verify with `mvn test` using
`PasswordHasherTest.hashesAreSaltedAndDoNotContainTheRawPassword`,
`PasswordHasherTest.matchesOnlyTheCorrectPassword`, and
`AuthServiceTest.registrationStoresOnlyAHasherProducedHash`.

## Story 2 — Log in

### 2.1 Successful login after registration

Fresh process: register `payam` / `secret123` (scenario 1.1), then `[GUEST_MENU]`:

| Step | Input |
|---|---|
| 1 | `2` |
| 2 | `  payam  ` |
| 3 | `secret123` |

Expected output lines:

```text
نام کاربری:
رمز عبور:
خوش آمدید، payam!
```

Then `[USER_MENU]` is printed.

### 2.2 Wrong password stays guest

Fresh process with registered `payam` / `secret123`, `[GUEST_MENU]`:

| Step | Input |
|---|---|
| 1 | `2` |
| 2 | `payam` |
| 3 | `wrong-pass` |

Expected output lines:

```text
نام کاربری:
رمز عبور:
نام کاربری یا رمز عبور نادرست است.
```

Then `[GUEST_MENU]` is printed again.

### 2.3 Unknown username gives the same message

Fresh process, `[GUEST_MENU]`:

| Step | Input |
|---|---|
| 1 | `2` |
| 2 | `nobody` |
| 3 | `secret123` |

Expected output lines:

```text
نام کاربری:
رمز عبور:
نام کاربری یا رمز عبور نادرست است.
```

Then `[GUEST_MENU]` is printed again.

## Story 3 — Log out

### 3.1 Logout ends the session and returns to the guest menu

Fresh process: register and log in as `payam` / `secret123`, then `[USER_MENU]`:

| Step | Input |
|---|---|
| 1 | `10` |

Expected output lines:

```text
از حساب خود خارج شدید.
```

Then `[GUEST_MENU]` is printed. The guest menu has no list/task operations; logging in
again is required before using US4–US12. At service level, every protected operation
after logout returns `NOT_LOGGED_IN`, which the console would show as
`لطفاً ابتدا وارد شوید.`; this is covered by
`TodoListServiceTest.protectedOperationsRequireLoginAgainAfterLogout`.

## Story 4 — Create a to-do list

### 4.1 Create a list and trim its name

Fresh process: register and log in as `payam` / `secret123`, `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `1` |
| 2 | `  Work  ` |

Expected output lines:

```text
نام فهرست:
فهرست با موفقیت ایجاد شد. شناسه: 1
```

### 4.2 Invalid list name

Same process as 4.1, `[USER_MENU]`.

1. `1`, then blank.
   Expected: `نام فهرست:`, `نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.`
2. After the next `[USER_MENU]`: `1`, then 41 copies of `x`.
   Expected: `نام فهرست:`, `نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.`

No list is created by either step.

### 4.3 Duplicate name for the same user

Same process after 4.1, `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `1` |
| 2 | `Work` |

Expected output lines:

```text
نام فهرست:
این نام فهرست قبلاً استفاده شده است.
```

A different user may create a list named `Work`; verify by logging out and registering
another user, then repeating 4.1.

## Story 5 — View to-do lists

### 5.1 No lists message

Fresh process: register and log in, `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `2` |

Expected output lines:

```text
شما هیچ فهرستی ندارید.
```

### 5.2 Empty list is shown with count 0

Fresh process: log in, create list `Work` (ID 1), then `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `2` |

Expected output lines:

```text
فهرست‌های شما:
شناسه: 1 | نام: Work | کارهای باقی‌مانده: 0
```

### 5.3 Pending count excludes done tasks

Fresh process: log in, create `Work` (list 1), add two tasks to list 1, mark task 1
done using `7` → `1` → `2`, then `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `2` |

Expected output lines:

```text
فهرست‌های شما:
شناسه: 1 | نام: Work | کارهای باقی‌مانده: 1
```

## Story 6 — Delete a to-do list

### 6.1 Delete an empty list

Fresh process: log in, create `Temp` (list 1), then `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `3` |
| 2 | `1` |
| 3 | `2` (after the next menu) |

Expected output lines:

```text
شناسه فهرست:
فهرست حذف شد.
شما هیچ فهرستی ندارید.
```

### 6.2 List with a pending task cannot be deleted

Fresh process: log in, create `Work` (list 1), add one task to list 1, then
`[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `3` |
| 2 | `1` |

Expected output lines:

```text
شناسه فهرست:
فهرست خالی نیست و قابل حذف نیست.
```

The task still exists (`5` → `1` shows it).

### 6.3 List with a done task still cannot be deleted

Continue from 6.2: mark task 1 done (`7` → `1` → `2`), then `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `3` |
| 2 | `1` |

Expected output lines:

```text
شناسه فهرست:
فهرست خالی نیست و قابل حذف نیست.
```

After deleting the task (`8` → `1` → `1`) and then deleting list 1 (`3` → `1`), the
list is removed.

### 6.4 Missing or foreign list ID

Logged-in user, `[USER_MENU]`:

| Step | Input |
|---|---|
| 1 | `3` |
| 2 | `999` |

Expected output lines:

```text
شناسه فهرست:
مورد یافت نشد
```

For a foreign ID: user A creates an empty list (ID 1), logs out, user B logs in and
enters `3` → `1`. Expected: `شناسه فهرست:`, `مورد یافت نشد`. User A's list still exists.

## Story 7 — Add a task

### 7.1 Add a task without due date

Fresh process: log in, create `Work` (list 1), then `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `4` |
| 2 | `1` |
| 3 | `  Buy milk  ` |
| 4 | `2` |
| 5 | blank |
| 6 | `5` (after the next menu) |
| 7 | `1` |

Expected output lines:

```text
شناسه فهرست:
عنوان کار:
اولویت (1=کم، 2=متوسط، 3=زیاد):
مهلت (yyyy-MM-dd یا خالی برای بدون مهلت):
کار با موفقیت اضافه شد. شناسه: 1
شناسه فهرست:
کارهای فهرست:
شناسه: 1 | عنوان: Buy milk | اولویت: متوسط | مهلت: بدون مهلت | وضعیت: انجام‌نشده
```

### 7.2 Duplicate titles are allowed

Fresh process: log in, create list 1, then add `Same` twice with priority `1` and blank
due date. Expected for both adds: `کار با موفقیت اضافه شد. شناسه: 1`, then
`کار با موفقیت اضافه شد. شناسه: 2`.

### 7.3 Due date today or later is accepted

Fresh process: log in, create list 1, add a task with priority `1` and due date
`2030-01-01`. Expected: `کار با موفقیت اضافه شد. شناسه: 1`. Viewing tasks shows
`مهلت: 2030-01-01`. A due date equal to `TODAY` is also accepted.

### 7.4 Invalid title

Fresh process: log in, create list 1, `[USER_MENU]`.

1. `4` → `1` → blank title → `1` → blank due date.
   Expected after the prompts: `عنوان کار باید بین ۱ تا ۸۰ نویسه باشد.`
   No task is added; the next valid add still gets ID 1.
2. With 81 characters in the title, the same message is shown.

### 7.5 Invalid priority menu number

Fresh process: log in, create list 1, `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `4` |
| 2 | `1` |
| 3 | `Any title` |
| 4 | `9` |

Expected output lines:

```text
شناسه فهرست:
عنوان کار:
اولویت (1=کم، 2=متوسط، 3=زیاد):
اولویت نامعتبر است. گزینه‌های مجاز: کم، متوسط، زیاد.
```

The due-date prompt is not shown and no task is added.

### 7.6 Invalid or past due date

Fresh process: log in, create list 1, add attempts with title `Bad date`, priority `1`,
due date `2020-01-01`, then another attempt with due date `2027-02-30`. Expected for
each:

```text
مهلت نامعتبر است؛ باید تاریخ میلادی واقعی به قالب yyyy-MM-dd و امروز یا بعد از امروز باشد.
```

No task is added after either rejection.

### 7.7 Missing or foreign list ID

Fresh process: log in, `[USER_MENU]`: `4` → `999` → `Title` → `1` → blank.
Expected output lines:

```text
شناسه فهرست:
عنوان کار:
اولویت (1=کم، 2=متوسط، 3=زیاد):
مهلت (yyyy-MM-dd یا خالی برای بدون مهلت):
مورد یافت نشد
```

For a foreign list ID (user A's list used while logged in as user B), the same
`مورد یافت نشد` is shown and user A's data is unchanged.

## Story 8 — View the tasks of a list

### 8.1 Task fields and `بدون مهلت`

Fresh process: log in, create list 1 `Work`, add task `Buy milk` (priority `2`, due
`2030-01-01`) and task `No due` (priority `3`, blank due date), then `[USER_MENU]`:
`5` → `1`.

Expected output lines:

```text
شناسه فهرست:
کارهای فهرست:
شناسه: 1 | عنوان: Buy milk | اولویت: متوسط | مهلت: 2030-01-01 | وضعیت: انجام‌نشده
شناسه: 2 | عنوان: No due | اولویت: زیاد | مهلت: بدون مهلت | وضعیت: انجام‌نشده
```

### 8.2 Empty list message

Fresh process: log in, create `Empty` (list 1), `[USER_MENU]`: `5` → `1`.

Expected output lines:

```text
شناسه فهرست:
این فهرست هیچ کاری ندارد.
```

### 8.3 Missing or foreign list ID

`5` → `999` (or another user's list ID):

Expected output lines:

```text
شناسه فهرست:
مورد یافت نشد
```

## Story 9 — Edit a task

### 9.1 Edit title, priority and due date together

Fresh process: log in, create list 1, add task `Old` (priority `1`, due `2030-01-01`),
then `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `6` |
| 2 | `1` |
| 3 | `  New  ` |
| 4 | `3` |
| 5 | `2030-01-05` |
| 6 | `5` (after the next menu) |
| 7 | `1` |

Expected output lines:

```text
شناسه کار:
عنوان جدید (خالی = بدون تغییر):
اولویت جدید (خالی = بدون تغییر، 1=کم، 2=متوسط، 3=زیاد):
مهلت جدید (خالی = بدون تغییر، - = حذف مهلت، yyyy-MM-dd):
کار با موفقیت ویرایش شد.
شناسه فهرست:
کارهای فهرست:
شناسه: 1 | عنوان: New | اولویت: زیاد | مهلت: 2030-01-05 | وضعیت: انجام‌نشده
```

### 9.2 Remove the due date with `-`

Continue from 9.1, `[USER_MENU]`: `6` → `1` → blank title → blank priority → `-`.
Expected after prompts: `کار با موفقیت ویرایش شد.` Viewing tasks shows:

```text
شناسه: 1 | عنوان: New | اولویت: زیاد | مهلت: بدون مهلت | وضعیت: انجام‌نشده
```

### 9.3 Blank lines keep all current values

Continue from 9.2, `[USER_MENU]`: `6` → `1` → blank → blank → blank.
Expected after prompts: `کار با موفقیت ویرایش شد.` The task is unchanged.

### 9.4 Invalid new value rejects the whole edit

Continue from 9.2, `[USER_MENU]`: `6` → `1` → `Changed` → `2` → `2020-01-01`.
Expected after prompts:

```text
مهلت نامعتبر است؛ باید تاریخ میلادی واقعی به قالب yyyy-MM-dd و امروز یا بعد از امروز باشد.
```

Viewing tasks still shows `New`, priority `زیاد`, and `بدون مهلت` (title and priority
were not changed). Invalid title or invalid priority produces
`عنوان کار باید بین ۱ تا ۸۰ نویسه باشد.` or
`اولویت نامعتبر است. گزینه‌های مجاز: کم، متوسط، زیاد.` and also changes nothing.

### 9.5 Done task cannot be edited

Fresh process: log in, create list 1, add task 1, mark it done (`7` → `1` → `2`),
then `[USER_MENU]`: `6` → `1` → `Anything` → `1` → blank.

Expected output lines:

```text
شناسه کار:
عنوان جدید (خالی = بدون تغییر):
اولویت جدید (خالی = بدون تغییر، 1=کم، 2=متوسط، 3=زیاد):
مهلت جدید (خالی = بدون تغییر، - = حذف مهلت، yyyy-MM-dd):
کار انجام‌شده قابل ویرایش نیست.
```

The task remains unchanged and done.

### 9.6 Missing or foreign task ID

`6` → `999` → `X` → `1` → blank. Expected after prompts: `مورد یافت نشد`. A foreign
task ID gives the same message and does not change the owner's task.

## Story 10 — Change task status

### 10.1 Pending → Done and pending count decreases

Fresh process: log in, create list 1, add two tasks (IDs 1 and 2), then `[USER_MENU]`.

1. `7` → `1` → `2`.
   Expected: `شناسه کار:`, `وضعیت جدید (1=انجام‌نشده، 2=انجام‌شده):`, `وضعیت کار تغییر کرد.`
2. `2` (view lists): line `شناسه: 1 | نام: Work | کارهای باقی‌مانده: 1` (for list name
   `Work`).
3. `5` → `1`: task 1 line ends with `| وضعیت: انجام‌شده`.

### 10.2 Done → Pending correction and count increases

Continue from 10.1: `7` → `1` → `1`.
Expected after prompts: `وضعیت کار تغییر کرد.` Viewing lists shows
`کارهای باقی‌مانده: 2`; viewing tasks shows task 1 with `وضعیت: انجام‌نشده`.

### 10.3 Rejecting the current status

With task 1 pending, `[USER_MENU]`: `7` → `1` → `1`.
Expected after prompts:

```text
وضعیت درخواستی با وضعیت فعلی کار یکسان است.
```

With task 1 done, `7` → `1` → `2` gives the same message. Counts do not change.

### 10.4 Invalid status menu number, missing or foreign task

1. `7` → `1` → `9` → expected `شناسه کار:`,
   `وضعیت جدید (1=انجام‌نشده، 2=انجام‌شده):`,
   `وضعیت نامعتبر است. گزینه‌های مجاز: ۱ (انجام‌نشده) یا ۲ (انجام‌شده).`
   No change.
2. `7` → `999` → `2` → expected `شناسه کار:`,
   `وضعیت جدید (1=انجام‌نشده، 2=انجام‌شده):`, `مورد یافت نشد`.
3. A foreign task ID gives the same `مورد یافت نشد` and keeps the task unchanged.

## Story 11 — Delete a task

### 11.1 Confirm deletion of a pending task

Fresh process: log in, create list 1, add task `First` (priority `1`, blank due date)
and task `Second` (priority `1`, blank due date), then `[USER_MENU]`.

| Step | Input |
|---|---|
| 1 | `8` |
| 2 | `1` |
| 3 | `1` |
| 4 | `5` (after the next menu) |
| 5 | `1` |

Expected output lines:

```text
شناسه کار:
آیا از حذف کار مطمئن هستید؟ (1=بله، 2=خیر):
کار حذف شد.
شناسه فهرست:
کارهای فهرست:
شناسه: 2 | عنوان: Second | اولویت: کم | مهلت: بدون مهلت | وضعیت: انجام‌نشده
```

(Only task 2 is shown; task 1 is gone.)

### 11.2 Cancel keeps the task

Fresh process with a task (ID 1), `[USER_MENU]`: `8` → `1` → `2`.
Expected after prompts: `حذف کار لغو شد.` The task is still shown by `5` → `1` and the
pending count is unchanged.

### 11.3 Done task can be deleted

With a done task (ID 1), `[USER_MENU]`: `8` → `1` → `1`.
Expected after prompts: `کار حذف شد.` Viewing tasks shows
`این فهرست هیچ کاری ندارد.`

### 11.4 Invalid confirmation answer keeps the task

With a task (ID 1), `[USER_MENU]`: `8` → `1` → `9`.
Expected output lines:

```text
شناسه کار:
آیا از حذف کار مطمئن هستید؟ (1=بله، 2=خیر):
پاسخ نامعتبر است؛ حذف انجام نشد.
```

The task remains.

### 11.5 Missing or foreign task ID

With a valid confirmation choice (`1` or `2`): `8` → `999` → `1`.
Expected output lines:

```text
شناسه کار:
آیا از حذف کار مطمئن هستید؟ (1=بله، 2=خیر):
مورد یافت نشد
```

A foreign task ID gives the same message and keeps the owner's task.

## Story 12 — View overdue tasks

Overdue tasks require a task due before `TODAY`. Because adding a task rejects past
due dates, create tasks on an earlier day and run this check later, or rely on the
movable-clock tests `TodoTaskServiceTest.overdueReport...` and
`ConsoleAppTest.overdueMenu...`.

### 12.1 Filtering, list names and ordering

Setup with the clock at 2027-01-01: log in, create lists `Alpha` (ID 1) and `Beta`
(ID 2), add:

- task 1 `old`, priority `3`, due `2027-01-05` in list 1
- task 2 `mid`, priority `1`, due `2027-01-08` in list 2
- task 3 `today`, priority `2`, due `2027-01-10` in list 1

Then run the check when `TODAY` is 2027-01-10, `[USER_MENU]`: `9`.

Expected output lines:

```text
کارهای عقب‌افتاده:
شناسه: 1 | عنوان: old | اولویت: زیاد | مهلت: 2027-01-05 | وضعیت: انجام‌نشده | فهرست: Alpha
شناسه: 2 | عنوان: mid | اولویت: کم | مهلت: 2027-01-08 | وضعیت: انجام‌نشده | فهرست: Beta
```

Task 3 (due today) is not listed.

### 12.2 Ties sort by task ID ascending and done tasks are excluded

On 2027-01-01 add three tasks with priority `1` and the same due date `2027-01-08`
in this order: task 1 `same-1` in `Alpha`, task 2 `same-2` in `Beta`, task 3
`same-3` in `Alpha`; mark task 1 done. On 2027-01-10 select `9`.

Expected output lines (task 1 excluded; task 2 before task 3):

```text
کارهای عقب‌افتاده:
شناسه: 2 | عنوان: same-2 | اولویت: کم | مهلت: 2027-01-08 | وضعیت: انجام‌نشده | فهرست: Beta
شناسه: 3 | عنوان: same-3 | اولویت: کم | مهلت: 2027-01-08 | وضعیت: انجام‌نشده | فهرست: Alpha
```

Other users' tasks never appear for the logged-in user.

### 12.3 No overdue tasks

Fresh process: log in, create list 1, add a task with a future due date, then
`[USER_MENU]`: `9`.

Expected output lines:

```text
هیچ کار عقب‌افتاده‌ای ندارید.
```

### 12.4 A task due today is not overdue

Create a task due exactly `TODAY` and select `9`: expected
`هیچ کار عقب‌افتاده‌ای ندارید.` On the next day (or with the clock moved forward one
day), selecting `9` lists that task.

## Cross-cutting input and exit behaviour

### C.1 Invalid menu input never crashes

Fresh process, `[GUEST_MENU]`: `abc`, then blank, then `0`.

Expected non-menu lines:

```text
گزینه نامعتبر است. لطفاً یک شماره معتبر وارد کنید.
گزینه نامعتبر است. لطفاً یک شماره معتبر وارد کنید.
خدانگهدار.
```

Exit code is `0`.

### C.2 Letters or blank where an ID is expected

Logged in, `[USER_MENU]`: `3` → `abc`.

Expected output lines:

```text
شناسه فهرست:
شناسه نامعتبر است. لطفاً یک عدد وارد کنید.
```

A blank ID line gives the same message. For `5` → blank, expected:
`شناسه فهرست:`, `شناسه نامعتبر است. لطفاً یک عدد وارد کنید.`

### C.3 End of input exits cleanly

Fresh process with immediate `EOF` at the first menu prompt.
Expected non-menu line: `پایان ورودی؛ برنامه بسته شد.` Exit code is `0`; no stack
trace.

`1` → `alice` → `EOF` at the password prompt similarly prints
`پایان ورودی؛ برنامه بسته شد.` and does not create an account.

### C.4 UTF-8 Persian input and output

Fresh process: register with username `  کاربر  ` and password `رمزعبور123`, then log
in with `کاربر` / `رمزعبور123`.

Expected non-prompt lines:

```text
ثبت‌نام با موفقیت انجام شد.
خوش آمدید، کاربر!
```
