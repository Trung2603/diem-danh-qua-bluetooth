package com.example.bai60;

import android.annotation.SuppressLint;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "AttendanceDB";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_USERS = "users";
    private static final String COLUMN_USERNAME = "username";
    private static final String COLUMN_PASSWORD = "password";
    private static final String COLUMN_ROLE = "role";

    private static final String TABLE_CLASSES = "classes";
    private static final String COLUMN_CLASS_NAME = "class_name";

    private static final String TABLE_STUDENTS = "students";
    private static final String COLUMN_STUDENT_NAME = "name";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + "("
                + COLUMN_USERNAME + " TEXT PRIMARY KEY,"
                + COLUMN_PASSWORD + " TEXT,"
                + COLUMN_ROLE + " TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_CLASSES + "("
                + COLUMN_CLASS_NAME + " TEXT PRIMARY KEY)");

        db.execSQL("CREATE TABLE " + TABLE_STUDENTS + "("
                + COLUMN_STUDENT_NAME + " TEXT PRIMARY KEY,"
                + COLUMN_CLASS_NAME + " TEXT,"
                + "FOREIGN KEY(" + COLUMN_CLASS_NAME + ") REFERENCES " + TABLE_CLASSES + "(" + COLUMN_CLASS_NAME + "))");

        // Thêm dữ liệu mẫu
        db.execSQL("INSERT INTO " + TABLE_USERS + " VALUES ('Nguyễn Minh Huy', '123', 'lecturer')");
        db.execSQL("INSERT INTO " + TABLE_USERS + " VALUES ('Tưởng Văn Anh Quân', '123', 'student')");
        db.execSQL("INSERT INTO " + TABLE_USERS + " VALUES ('Trương Đức Trung', '123', 'student')");
        db.execSQL("INSERT INTO " + TABLE_USERS + " VALUES ('Nguyễn Văn A', '123', 'student')");
        db.execSQL("INSERT INTO " + TABLE_USERS + " VALUES ('Nguyễn Văn B', '123', 'student')");

        db.execSQL("INSERT INTO " + TABLE_CLASSES + " VALUES ('Lập trình A')");
        db.execSQL("INSERT INTO " + TABLE_CLASSES + " VALUES ('Lập trình B')");

        db.execSQL("INSERT INTO " + TABLE_STUDENTS + " VALUES ('Tưởng Văn Anh Quân', 'Lập trình A')");
        db.execSQL("INSERT INTO " + TABLE_STUDENTS + " VALUES ('Trương Đức Trung', 'Lập trình A')");
        db.execSQL("INSERT INTO " + TABLE_STUDENTS + " VALUES ('Nguyễn Văn A', 'Lập trình B')");
        db.execSQL("INSERT INTO " + TABLE_STUDENTS + " VALUES ('Nguyễn Văn B', 'Lập trình B')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_STUDENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CLASSES);
        onCreate(db);
    }

    public boolean validateUser(String username, String password, String role) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS,
                new String[]{COLUMN_USERNAME},
                COLUMN_USERNAME + "=? AND " + COLUMN_PASSWORD + "=? AND " + COLUMN_ROLE + "=?",
                new String[]{username, password, role},
                null, null, null);

        boolean isValid = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return isValid;
    }

    public Cursor getAllClasses() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_CLASSES, null);
    }

    public Cursor getStudentsByClass(String className) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_STUDENTS + " WHERE class_name = ?", new String[]{className});
    }

    public ArrayList<String> getAllClassNames() {
        ArrayList<String> classList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_CLASSES, null);

        if (cursor != null) {
            while (cursor.moveToNext()) {
                @SuppressLint("Range")
                String className = cursor.getString(cursor.getColumnIndex("class_name"));
                classList.add(className);
            }
            cursor.close();
        }
        return classList;
    }
}
