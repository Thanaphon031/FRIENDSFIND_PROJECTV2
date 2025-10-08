package com.example.appfiendsfind;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.appfiendsfind.databinding.ActivityChooseBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class ChooseActivity extends AppCompatActivity {

    private ActivityChooseBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    // --- [1. เพิ่ม] ประกาศ ActivityResultLauncher ---
    private ActivityResultLauncher<Intent> editProfileLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChooseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // --- [2. เพิ่ม] ลงทะเบียน Launcher เพื่อรอรับผลลัพธ์ ---
        editProfileLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    // บล็อคนี้จะทำงานเมื่อผู้ใช้กลับมาจากหน้า EditProfile
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        Log.d("ChooseActivity", "กลับมาจาก EditProfile, กำลังโหลดข้อมูลโปรไฟล์ใหม่...");
                        // สั่งให้โหลดข้อมูลโปรไฟล์ใหม่ทันที
                        loadUserProfile();
                    }
                }
        );

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            goToLoginActivity();
            return;
        }

        loadUserProfile();
        setupClickListeners();

        binding.btnActivities.setSelected(true);
    }

    private void loadUserProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        String userId = currentUser.getUid();
        mDatabase.child("Users").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    User user = dataSnapshot.getValue(User.class);
                    if (user == null) return;

                    // แสดงข้อมูลที่ดึงมาใหม่
                    binding.tvNickname.setText(user.getNickname());
                    binding.tvAge.setText("อายุ: " + user.getAge());

                    // --- [4. แก้ไข] Logic การแสดงสถานะ ---
                    String statusText;
                    if ("Student".equals(user.getStatus())) {
                        // ถ้าเป็นนักเรียน ให้แสดง "สาขา"
                        statusText = "สาขา: " + (user.getMajor() != null ? user.getMajor() : "-");
                    } else if ("General Public".equals(user.getStatus())) {
                        // ถ้าเป็นคนทั่วไป ให้แสดง "อาชีพ"
                        statusText = "อาชีพ: " + (user.getOccupation() != null ? user.getOccupation() : "-");
                    } else {
                        statusText = "สถานะ: ไม่ระบุ";
                    }
                    binding.tvMajorOccupation.setText(statusText);
                    // --- [สิ้นสุดการแก้ไข] ---

                    // โหลดรูปภาพ
                    Glide.with(ChooseActivity.this)
                            .load(user.getImageUri())
                            .circleCrop()
                            .placeholder(R.drawable.baseline_account_circle_24)
                            .error(R.drawable.baseline_account_circle_24) // รูป fallback
                            .into(binding.imgProfile);
                } else {
                    Toast.makeText(ChooseActivity.this, "ไม่พบข้อมูลโปรไฟล์", Toast.LENGTH_SHORT).show();
                    // อาจจะบังคับให้ไปหน้าสร้างโปรไฟล์
                    // startActivity(new Intent(ChooseActivity.this, CreateProfileActivity.class));
                    // finish();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(ChooseActivity.this, "ไม่สามารถโหลดข้อมูลได้: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupClickListeners() {
        // ปุ่ม Bottom bar
        binding.btnHome.setOnClickListener(v -> finish()); // กด Home เพื่อกลับไปหน้าก่อนหน้า
        binding.btnActivities.setOnClickListener(v -> {});

        // --- [3. แก้ไข] เปลี่ยนไปใช้ Launcher ตอนกดปุ่มโปรไฟล์ ---
        binding.btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(ChooseActivity.this, EditProfileActivity.class);
            editProfileLauncher.launch(intent); // เปิดหน้า EditProfile ผ่าน Launcher
        });
        // --- [สิ้นสุดการแก้ไข] ---

        // การ์ดเลือกสนาม (ทำงานปกติ)
        binding.cardStadium1.setOnClickListener(v -> {
            startActivity(new Intent(ChooseActivity.this, StadiumActivity1.class));
        });

        binding.cardStadium2.setOnClickListener(v -> {
            startActivity(new Intent(ChooseActivity.this, StadiumActivity2.class));
        });

        binding.cardStadiumBlack.setOnClickListener(v -> {
            startActivity(new Intent(ChooseActivity.this, StadiumActivityBlack.class));
        });

        binding.cardStadiumSun.setOnClickListener(v -> {
            startActivity(new Intent(ChooseActivity.this, StadiumActivitySun.class));
        });
    }

    private void goToLoginActivity() {
        Toast.makeText(this, "เซสชันหมดอายุ กรุณาเข้าสู่ระบบอีกครั้ง", Toast.LENGTH_LONG).show();
        Intent intent = new Intent(ChooseActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
