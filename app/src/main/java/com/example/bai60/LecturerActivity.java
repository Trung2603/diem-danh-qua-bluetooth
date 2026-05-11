package com.example.bai60;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;

public class LecturerActivity extends AppCompatActivity {
    private static final String TAG = "LecturerActivity";
    private static final String APP_NAME = "AttendanceApp";
    private static final UUID MY_UUID = UUID.fromString("8ce255c0-200a-11e0-ac64-0800200c9a66");

    private TextView tvLecturerInfo;
    private ListView lvStudents;
    private Spinner spinnerClass;
    private StudentAdapter studentAdapter;
    private ArrayList<String> studentList;
    private BluetoothAdapter bluetoothAdapter;
    private AcceptThread acceptThread;
    private HashSet<String> attendedStudents;
    private DatabaseHelper databaseHelper;
    private String selectedClass = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lecturer);

        tvLecturerInfo = findViewById(R.id.tvLecturerInfo);
        lvStudents = findViewById(R.id.lvStudents);
        spinnerClass = findViewById(R.id.spinnerClass);

        Intent intent = getIntent();
        String username = intent.getStringExtra("username");
        if ("Nguyễn Minh Huy".equals(username)) {
            tvLecturerInfo.setText("Tên: " + username + "\nMôn: Lập Trình Di Động");
        }

        databaseHelper = new DatabaseHelper(this);
        studentList = new ArrayList<>();
        attendedStudents = new HashSet<>();

        studentAdapter = new StudentAdapter(this, studentList, attendedStudents);
        lvStudents.setAdapter(studentAdapter);

        setupClassSpinner();

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Thiết bị không hỗ trợ Bluetooth", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            Toast.makeText(this, "Vui lòng bật Bluetooth", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        checkBluetoothPermissions();
    }

    private void setupClassSpinner() {
        ArrayList<String> classes = new ArrayList<>();
        classes.add("Hãy chọn lớp");
        classes.addAll(databaseHelper.getAllClassNames());

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, classes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClass.setAdapter(adapter);

        spinnerClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();
                if (!selected.equals("Hãy chọn lớp")) {
                    selectedClass = selected;
                    loadStudentsFromDatabase(selectedClass);
                } else {
                    studentList.clear();
                    studentAdapter.notifyDataSetChanged();
                    selectedClass = "";
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadStudentsFromDatabase(String className) {
        studentList.clear();
        Cursor cursor = databaseHelper.getStudentsByClass(className);

        if (cursor != null) {
            try {
                int nameIndex = cursor.getColumnIndex("name");
                if (nameIndex != -1) {
                    while (cursor.moveToNext()) {
                        studentList.add(cursor.getString(nameIndex));
                    }
                } else {
                    Toast.makeText(this, "Lỗi: Cột 'name' không tồn tại", Toast.LENGTH_LONG).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Lỗi khi đọc dữ liệu: " + e.getMessage(), Toast.LENGTH_LONG).show();
            } finally {
                cursor.close();
            }
        }

        studentAdapter.notifyDataSetChanged();
    }

    private void checkBluetoothPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
            }, 1);
        } else {
            startAcceptThread();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startAcceptThread();
            } else {
                Toast.makeText(this, "Bạn cần cấp quyền Bluetooth để sử dụng chức năng này", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    private void startAcceptThread() {
        if (acceptThread == null) {
            acceptThread = new AcceptThread();
            acceptThread.start();
        }
    }

    private class AcceptThread extends Thread {
        private BluetoothServerSocket serverSocket;

        @SuppressLint("MissingPermission")
        public AcceptThread() {
            try {
                serverSocket = bluetoothAdapter.listenUsingRfcommWithServiceRecord(APP_NAME, MY_UUID);
            } catch (IOException e) {
                Log.e(TAG, "Lỗi khi mở socket", e);
            }
        }

        public void run() {
            BluetoothSocket socket;
            while (serverSocket != null) {
                try {
                    socket = serverSocket.accept();
                    if (socket != null) {
                        manageConnectedSocket(socket);
                    }
                } catch (IOException e) {
                    Log.e(TAG, "Lỗi khi chấp nhận kết nối", e);
                    break;
                }
            }
        }

        public void cancel() {
            try {
                if (serverSocket != null) serverSocket.close();
            } catch (IOException e) {
                Log.e(TAG, "Không thể đóng server socket", e);
            }
        }
    }

    private void manageConnectedSocket(BluetoothSocket socket) {
        new ConnectedThread(socket).start();
    }

    private class ConnectedThread extends Thread {
        private final BluetoothSocket socket;
        private final InputStream inStream;
        private final OutputStream outStream;

        public ConnectedThread(BluetoothSocket socket) {
            this.socket = socket;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;

            try {
                tmpIn = socket.getInputStream();
                tmpOut = socket.getOutputStream();
            } catch (IOException e) {
                Log.e(TAG, "Lỗi khi lấy luồng dữ liệu", e);
            }

            inStream = tmpIn;
            outStream = tmpOut;
        }

        public void run() {
            byte[] buffer = new byte[1024];
            int numBytes;

            try {
                numBytes = inStream.read(buffer);
                String receivedMessage = new String(buffer, 0, numBytes);
                Log.d(TAG, "Nhận: " + receivedMessage);

                runOnUiThread(() -> {
                    if (!selectedClass.isEmpty()) {
                        Toast.makeText(LecturerActivity.this, "Điểm danh: " + receivedMessage, Toast.LENGTH_SHORT).show();
                        attendedStudents.add(receivedMessage);
                        studentAdapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(LecturerActivity.this, "Chưa chọn lớp!", Toast.LENGTH_SHORT).show();
                    }
                });

                sendMessage("ACK");

            } catch (IOException e) {
                Log.e(TAG, "Ngắt kết nối", e);
            } finally {
                try {
                    socket.close(); // Đảm bảo đóng kết nối sau khi xong
                } catch (IOException e) {
                    Log.e(TAG, "Không thể đóng socket", e);
                }
            }
        }

        public void sendMessage(String message) {
            try {
                outStream.write(message.getBytes());
            } catch (IOException e) {
                Log.e(TAG, "Lỗi gửi dữ liệu", e);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (acceptThread != null) {
            acceptThread.cancel();
        }
    }
}
