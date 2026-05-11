package com.example.bai60;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class StudentActivity extends AppCompatActivity {

    private static final String TAG = "StudentActivity";
    private static final UUID MY_UUID = UUID.fromString("8ce255c0-200a-11e0-ac64-0800200c9a66");
    private static final String LECTURER_DEVICE_NAME = "giangvien";
    private static final int REQUEST_BLUETOOTH_PERMISSIONS = 1;

    private TextView tvStudentInfo;
    private Button btnCheckIn;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket bluetoothSocket;
    private ConnectThread connectThread;
    private String studentName;

    // Map to store student information
    private Map<String, String> studentInfoMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student);

        tvStudentInfo = findViewById(R.id.tvStudentInfo);
        btnCheckIn = findViewById(R.id.btnCheckIn);

        // Initialize student information map
        studentInfoMap = new HashMap<>();
        studentInfoMap.put("Tưởng Văn Anh Quân", "Tên: Tưởng Văn Anh Quân\nMã sv: 222001488");
        studentInfoMap.put("Trương Đức Trung", "Tên: Trương Đức Trung\nMã sv: 2220014");
        studentInfoMap.put("Nguyễn Văn A", "Tên: Nguyễn Văn A\nMã sv: 2220015");
        studentInfoMap.put("Nguyễn Văn B", "Tên: Nguyễn Văn B\nMã sv: 2220016");
        // Get student information from intent
        Intent intent = getIntent();
        String username = intent.getStringExtra("username");

        // Set student information based on username
        if (username != null && studentInfoMap.containsKey(username)) {
            studentName = username;
            tvStudentInfo.setText(studentInfoMap.get(username));
        } else {
            studentName = username;
            tvStudentInfo.setText("Tên: " + studentName);
        }

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth không được hỗ trợ trên thiết bị này", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnCheckIn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d(TAG, "Check In button clicked");
                startBluetoothScanning();
            }
        });
    }

    private void startBluetoothScanning() {
        Log.d(TAG, "Starting Bluetooth scanning");
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
            }, REQUEST_BLUETOOTH_PERMISSIONS);
        } else {
            doBluetoothScanning();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_BLUETOOTH_PERMISSIONS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                doBluetoothScanning();
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void doBluetoothScanning() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.BLUETOOTH_SCAN}, REQUEST_BLUETOOTH_PERMISSIONS);
            return;
        }

        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
        for (BluetoothDevice device : pairedDevices) {
            Log.d(TAG, "Paired device found: " + device.getName());
            if (device.getName().contains(LECTURER_DEVICE_NAME)) {
                connectToLecturerDevice(device);
                return;
            }
        }
        Toast.makeText(this, "Lecturer device not found", Toast.LENGTH_SHORT).show();
    }

    private void connectToLecturerDevice(BluetoothDevice device) {
        connectThread = new ConnectThread(device);
        connectThread.start();
    }

    private class ConnectThread extends Thread {
        private final BluetoothSocket mmSocket;
        private final BluetoothDevice mmDevice;
        private final InputStream mmInStream;
        private final OutputStream mmOutStream;

        @SuppressLint("MissingPermission")
        public ConnectThread(BluetoothDevice device) {
            BluetoothSocket tmp = null;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;
            mmDevice = device;

            try {
                tmp = mmDevice.createRfcommSocketToServiceRecord(MY_UUID);
                tmpIn = tmp.getInputStream();
                tmpOut = tmp.getOutputStream();
            } catch (IOException e) {
                Log.e(TAG, "Socket's create() method failed", e);
            }
            mmSocket = tmp;
            mmInStream = tmpIn;
            mmOutStream = tmpOut;
        }

        @SuppressLint("MissingPermission")
        public void run() {
            bluetoothAdapter.cancelDiscovery();

            try {
                mmSocket.connect();
                runOnUiThread(() -> Toast.makeText(StudentActivity.this, "Connected to lecturer", Toast.LENGTH_SHORT).show());
                sendMessage(studentName);
                listenForAcknowledgement();
            } catch (IOException connectException) {
                Log.e(TAG, "Could not connect to the lecturer device", connectException);
                runOnUiThread(() -> Toast.makeText(StudentActivity.this, "Failed to connect to lecturer", Toast.LENGTH_SHORT).show());
                try {
                    mmSocket.close();
                } catch (IOException closeException) {
                    Log.e(TAG, "Could not close the client socket", closeException);
                }
                return;
            }

            bluetoothSocket = mmSocket;
        }

        public void sendMessage(String message) {
            try {
                mmOutStream.write(message.getBytes());
            } catch (IOException e) {
                Log.e(TAG, "Error occurred when sending data", e);
            }
        }

        public void listenForAcknowledgement() {
            byte[] buffer = new byte[1024];
            int numBytes;

            try {
                numBytes = mmInStream.read(buffer);
                String receivedMessage = new String(buffer, 0, numBytes);
                Log.d(TAG, "Received message: " + receivedMessage);

                if (receivedMessage.equals("ACK")) {
                    runOnUiThread(() -> Toast.makeText(StudentActivity.this, "Attendance acknowledged", Toast.LENGTH_SHORT).show());
                }
            } catch (IOException e) {
                Log.e(TAG, "Error occurred when reading data", e);
            }
        }

        public void cancel() {
            try {
                mmSocket.close();
            } catch (IOException e) {
                Log.e(TAG, "Could not close the client socket", e);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (connectThread != null) {
            connectThread.cancel();
        }
    }
}