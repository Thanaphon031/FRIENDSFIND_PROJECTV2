package com.example.appfiendsfind;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.appfiendsfind.databinding.ActivityCreateProfileBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

// --- Import ที่จำเป็นสำหรับ Cloudinary v2 ---
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import java.io.ByteArrayOutputStream; // <<< เพิ่ม import นี้
import java.io.InputStream;
// --- สิ้นสุด Import ---

import java.util.HashMap;
import java.util.Map;

public class CreateProfileActivity extends AppCompatActivity {

    private ActivityCreateProfileBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference userDatabaseRef;
    private Uri imageUri;
    private ProgressDialog progressDialog;

    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    imageUri = result.getData().getData();
                    binding.profileImage.setImageURI(imageUri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            goToLogin();
            return;
        }

        progressDialog = new ProgressDialog(this);
        progressDialog.setTitle("กำลังสร้างโปรไฟล์");
        progressDialog.setCancelable(false);

        userDatabaseRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());
        setupListeners();
    }

    private void setupListeners() {
        binding.profileImage.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            activityResultLauncher.launch(intent);
        });

        binding.statusRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.student_button) {
                binding.majorLayout.setVisibility(View.VISIBLE);
                binding.occupationLayout.setVisibility(View.GONE);
                binding.occupationLabel.setText("");
            } else if (checkedId == R.id.generalpublic_button) {
                binding.majorLayout.setVisibility(View.GONE);
                binding.occupationLayout.setVisibility(View.VISIBLE);
                binding.majorLabel.setText("");
            }
        });

        binding.createButton.setOnClickListener(v -> validateAndSaveProfile());
    }

    private void validateAndSaveProfile() {
        String nickname = binding.nicknameLabel.getText().toString().trim();
        String age = binding.ageLabel.getText().toString().trim();

        if (nickname.isEmpty() || age.isEmpty() || binding.genderRadioGroup.getCheckedRadioButtonId() == -1 || binding.statusRadioGroup.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "กรุณากรอกข้อมูลที่จำเป็นให้ครบถ้วน", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.createButton.setEnabled(false);
        progressDialog.setMessage("กำลังเตรียมข้อมูล...");
        progressDialog.show();

        if (imageUri != null) {
            // ถ้ามีรูป ให้เรียกอัปโหลดไปที่ Cloudinary
            uploadToCloudinary(imageUri);
        } else {
            // ไม่มีรูป ก็บันทึกข้อมูลเลย (ไม่มี imageUrl)
            saveProfileData(null);
        }
    }

    // =====================================================================
    // ===== โค้ดอัปโหลดที่แก้ไขแล้ว ให้รองรับ Android ทุกเวอร์ชัน =====
    // =====================================================================
    private void uploadToCloudinary(Uri imageUri) {
        progressDialog.setMessage("กำลังอัปโหลดรูปภาพ...");

        // ใช้ Thread แยกเพื่อไม่ให้ UI ค้าง
        new Thread(() -> {
            try {
                // 1. สร้าง Map สำหรับเก็บข้อมูลการตั้งค่า Cloudinary ของคุณ
                Map<String, String> config = new HashMap<>();
                config.put("cloud_name", "dnzvpzilv"); // <-- ใช้ KEY ของคุณ
                config.put("api_key", "462284181612454");      // <-- ใช้ KEY ของคุณ
                config.put("api_secret", "OxVgtkKN6bmDCJOE9nGrerrUPiY"); // <-- ใช้ KEY ของคุณ

                // 2. สร้าง Instance ของ Cloudinary ด้วยข้อมูลของคุณ
                Cloudinary cloudinary = new Cloudinary(config);

                // 3. แปลง Uri เป็น InputStream
                InputStream inputStream = getContentResolver().openInputStream(imageUri);

                // 4. แปลง InputStream เป็น byte array (วิธีที่รองรับทุกเวอร์ชัน)
                ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    byteStream.write(buffer, 0, bytesRead);
                }
                byte[] imageBytes = byteStream.toByteArray();

                // 5. อัปโหลดไฟล์ byte array ที่ได้มา และรอผลลัพธ์
                Map uploadResult = cloudinary.uploader().upload(imageBytes, ObjectUtils.emptyMap());

                // 6. ดึง URL ของรูปภาพที่อัปโหลดสำเร็จ
                String imageUrl = (String) uploadResult.get("secure_url");
                Log.d("Cloudinary", "Upload Success! URL: " + imageUrl);

                // เมื่อสำเร็จแล้ว ให้กลับไปทำงานที่ Main Thread เพื่อบันทึกข้อมูล
                runOnUiThread(() -> {
                    saveProfileData(imageUrl);
                });

            } catch (Exception e) {
                e.printStackTrace();
                // หากเกิดข้อผิดพลาด ให้กลับไปที่ Main Thread เพื่อปิด ProgressDialog และแจ้งเตือน
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    binding.createButton.setEnabled(true);
                    Toast.makeText(CreateProfileActivity.this, "เกิดข้อผิดพลาดในการอัปโหลด: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }


    private void saveProfileData(String imageUrl) {
        progressDialog.setMessage("กำลังบันทึกข้อมูล...");

        String nickname = binding.nicknameLabel.getText().toString().trim();
        String age = binding.ageLabel.getText().toString().trim();
        RadioButton selectedGender = findViewById(binding.genderRadioGroup.getCheckedRadioButtonId());
        String gender = selectedGender.getText().toString();
        RadioButton selectedStatus = findViewById(binding.statusRadioGroup.getCheckedRadioButtonId());
        String status = selectedStatus.getText().toString();
        String major = binding.majorLabel.getText().toString().trim();
        String occupation = binding.occupationLabel.getText().toString().trim();

        Map<String, Object> profileUpdates = new HashMap<>();
        profileUpdates.put("nickname", nickname);
        profileUpdates.put("age", age);
        profileUpdates.put("gender", gender);
        profileUpdates.put("status", status);

        if (imageUrl != null) {
            profileUpdates.put("imageUrl", imageUrl);
        }

        if (status.equals("Student") && !major.isEmpty()) {
            profileUpdates.put("major", major);
        } else if (status.equals("General Public") && !occupation.isEmpty()) {
            profileUpdates.put("occupation", occupation);
        }

        userDatabaseRef.updateChildren(profileUpdates).addOnCompleteListener(task -> {
            progressDialog.dismiss();
            if (task.isSuccessful()) {
                Toast.makeText(this, "สร้างโปรไฟล์สำเร็จ!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "บันทึกข้อมูลล้มเหลว: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                binding.createButton.setEnabled(true);
            }
        });
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
