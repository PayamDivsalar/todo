package com.payamdivsalar.todo.ui;

public final class Messages {
    private Messages() {
    }

    public static final String GUEST_MENU_TITLE = "=== منوی مهمان ===";
    public static final String USER_MENU_TITLE = "=== منوی کاربر ===";
    public static final String MENU_REGISTER = "1) ثبت‌نام";
    public static final String MENU_LOGIN = "2) ورود";
    public static final String MENU_EXIT = "0) خروج";
    public static final String MENU_CREATE_LIST = "1) ایجاد فهرست";
    public static final String MENU_VIEW_LISTS = "2) مشاهده فهرست‌ها";
    public static final String MENU_DELETE_LIST = "3) حذف فهرست";
    public static final String MENU_ADD_TASK = "4) افزودن کار";
    public static final String MENU_VIEW_TASKS = "5) مشاهده کارهای فهرست";
    public static final String MENU_EDIT_TASK = "6) ویرایش کار";
    public static final String MENU_CHANGE_STATUS = "7) تغییر وضعیت کار";
    public static final String MENU_DELETE_TASK = "8) حذف کار";
    public static final String MENU_OVERDUE = "9) مشاهده کارهای عقب‌افتاده";
    public static final String MENU_LOGOUT = "10) خروج از حساب";
    public static final String MENU_PROMPT = "انتخاب شما:";

    public static final String INVALID_MENU_CHOICE = "گزینه نامعتبر است. لطفاً یک شماره معتبر وارد کنید.";
    public static final String INVALID_ID = "شناسه نامعتبر است. لطفاً یک عدد وارد کنید.";
    public static final String INVALID_PRIORITY = "اولویت نامعتبر است. گزینه‌های مجاز: کم، متوسط، زیاد.";
    public static final String INVALID_STATUS = "وضعیت نامعتبر است. گزینه‌های مجاز: ۱ (انجام‌نشده) یا ۲ (انجام‌شده).";
    public static final String INVALID_CONFIRMATION = "پاسخ نامعتبر است؛ حذف انجام نشد.";

    public static final String PROMPT_USERNAME = "نام کاربری:";
    public static final String PROMPT_PASSWORD = "رمز عبور:";
    public static final String REGISTER_SUCCESS = "ثبت‌نام با موفقیت انجام شد.";
    public static final String REQUIRED_FIELD = "وارد کردن نام کاربری و رمز عبور الزامی است.";
    public static final String USERNAME_TAKEN = "این نام کاربری قبلاً ثبت شده است.";
    public static final String PASSWORD_TOO_SHORT = "رمز عبور باید دست‌کم ۸ نویسه باشد.";
    public static final String LOGIN_FAILED = "نام کاربری یا رمز عبور نادرست است.";
    public static final String LOGOUT_SUCCESS = "از حساب خود خارج شدید.";
    public static final String LOGIN_REQUIRED = "لطفاً ابتدا وارد شوید.";
    public static final String NOT_FOUND = "مورد یافت نشد";

    public static final String PROMPT_LIST_NAME = "نام فهرست:";
    public static final String LIST_CREATED_PREFIX = "فهرست با موفقیت ایجاد شد. شناسه: ";
    public static final String INVALID_LIST_NAME = "نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.";
    public static final String LIST_NAME_TAKEN = "این نام فهرست قبلاً استفاده شده است.";
    public static final String NO_LISTS = "شما هیچ فهرستی ندارید.";
    public static final String LISTS_HEADER = "فهرست‌های شما:";
    public static final String LIST_LINE_FORMAT = "شناسه: %d | نام: %s | کارهای باقی‌مانده: %d";
    public static final String PROMPT_LIST_ID = "شناسه فهرست:";
    public static final String LIST_DELETED = "فهرست حذف شد.";
    public static final String LIST_NOT_EMPTY = "فهرست خالی نیست و قابل حذف نیست.";

    public static final String PROMPT_TASK_TITLE = "عنوان کار:";
    public static final String PROMPT_PRIORITY = "اولویت (1=کم، 2=متوسط، 3=زیاد):";
    public static final String PROMPT_DUE_DATE = "مهلت (yyyy-MM-dd یا خالی برای بدون مهلت):";
    public static final String TASK_ADDED_PREFIX = "کار با موفقیت اضافه شد. شناسه: ";
    public static final String INVALID_TITLE = "عنوان کار باید بین ۱ تا ۸۰ نویسه باشد.";
    public static final String INVALID_DUE_DATE =
            "مهلت نامعتبر است؛ باید تاریخ میلادی واقعی به قالب yyyy-MM-dd و امروز یا بعد از امروز باشد.";
    public static final String NO_TASKS = "این فهرست هیچ کاری ندارد.";
    public static final String TASKS_HEADER = "کارهای فهرست:";
    public static final String NO_DUE_DATE = "بدون مهلت";
    public static final String TASK_LINE_FORMAT =
            "شناسه: %d | عنوان: %s | اولویت: %s | مهلت: %s | وضعیت: %s";

    public static final String PROMPT_TASK_ID = "شناسه کار:";
    public static final String PROMPT_EDIT_TITLE = "عنوان جدید (خالی = بدون تغییر):";
    public static final String PROMPT_EDIT_PRIORITY =
            "اولویت جدید (خالی = بدون تغییر، 1=کم، 2=متوسط، 3=زیاد):";
    public static final String PROMPT_EDIT_DUE_DATE =
            "مهلت جدید (خالی = بدون تغییر، - = حذف مهلت، yyyy-MM-dd):";
    public static final String TASK_EDITED = "کار با موفقیت ویرایش شد.";
    public static final String TASK_DONE = "کار انجام‌شده قابل ویرایش نیست.";

    public static final String PROMPT_NEW_STATUS = "وضعیت جدید (1=انجام‌نشده، 2=انجام‌شده):";
    public static final String STATUS_CHANGED = "وضعیت کار تغییر کرد.";
    public static final String SAME_STATUS = "وضعیت درخواستی با وضعیت فعلی کار یکسان است.";

    public static final String PROMPT_CONFIRM_DELETE = "آیا از حذف کار مطمئن هستید؟ (1=بله، 2=خیر):";
    public static final String TASK_DELETED = "کار حذف شد.";
    public static final String DELETION_CANCELLED = "حذف کار لغو شد.";

    public static final String NO_OVERDUE = "هیچ کار عقب‌افتاده‌ای ندارید.";
    public static final String OVERDUE_HEADER = "کارهای عقب‌افتاده:";
    public static final String OVERDUE_LINE_FORMAT =
            "شناسه: %d | عنوان: %s | اولویت: %s | مهلت: %s | وضعیت: %s | فهرست: %s";

    public static final String DATA_ACCESS_ERROR = "خطا در دسترسی به داده‌ها. لطفاً دوباره تلاش کنید.";
    public static final String END_OF_INPUT = "پایان ورودی؛ برنامه بسته شد.";
    public static final String GOODBYE = "خدانگهدار.";

    public static String welcome(String username) {
        return "خوش آمدید، " + username + "!";
    }

    public static String forError(com.payamdivsalar.todo.service.ErrorCode error) {
        return switch (error) {
            case REQUIRED_FIELD -> Messages.REQUIRED_FIELD;
            case USERNAME_TAKEN -> Messages.USERNAME_TAKEN;
            case PASSWORD_TOO_SHORT -> Messages.PASSWORD_TOO_SHORT;
            case INVALID_CREDENTIALS -> Messages.LOGIN_FAILED;
            case NOT_LOGGED_IN -> Messages.LOGIN_REQUIRED;
            case INVALID_LIST_NAME -> Messages.INVALID_LIST_NAME;
            case LIST_NAME_TAKEN -> Messages.LIST_NAME_TAKEN;
            case NOT_FOUND -> Messages.NOT_FOUND;
            case LIST_NOT_EMPTY -> Messages.LIST_NOT_EMPTY;
            case INVALID_TITLE -> Messages.INVALID_TITLE;
            case INVALID_PRIORITY -> Messages.INVALID_PRIORITY;
            case INVALID_DUE_DATE -> Messages.INVALID_DUE_DATE;
            case TASK_DONE -> Messages.TASK_DONE;
            case SAME_STATUS -> Messages.SAME_STATUS;
            case INVALID_STATUS -> Messages.INVALID_STATUS;
            case DATA_ACCESS_ERROR -> Messages.DATA_ACCESS_ERROR;
        };
    }
}
