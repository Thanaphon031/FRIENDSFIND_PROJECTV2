package com.example.appfiendsfind;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.appfiendsfind.databinding.ActivityHomeBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference rootRef, usersRef, activityGroupsRef, userActivitiesRef;
    private ValueEventListener currentActivityListener;
    private ValueEventListener userActivityListener; // <--- [เพิ่ม] ประกาศที่นี่เพื่อให้ถอด listener ได้
    private String currentActivityId;

    private ParticipantCardAdapter participantCardAdapter;
    private List<ParticipantData> participantDataList;

    // Launcher สำหรับรอรับผลลัพธ์จากหน้า EditProfile
    private ActivityResultLauncher<Intent> editProfileLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            goToLoginActivity();
            return;
        }

        // ลงทะเบียน Launcher เพื่อรอรับผลลัพธ์
        editProfileLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        Log.d("HomeActivity", "กลับมาจาก EditProfile, กำลังโหลด Header ใหม่...");
                        loadUserProfileHeader(); // โหลดข้อมูล Header ใหม่
                        // ถ้ากำลังอยู่ในกิจกรรม ให้โหลดข้อมูลกิจกรรมใหม่ด้วยเผื่อมีการเปลี่ยนรูป
                        if (currentActivityId != null && !currentActivityId.isEmpty()) {
                            loadActivityGroupAndParticipants(currentActivityId);
                        }
                    }
                }
        );

        initFirebase();
        setupRecyclerView();
        setupClickListeners();

        binding.btnHome.setSelected(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // โหลดข้อมูลทั้งหมดเมื่อกลับมาที่หน้านี้
        loadAllData();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // ถอด Listener ทั้งหมดเมื่อออกจากหน้า เพื่อป้องกัน Memory Leak
        removeListeners();
    }

    private void removeListeners() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null && userActivityListener != null) {
            userActivitiesRef.child(user.getUid()).removeEventListener(userActivityListener);
        }
        if (currentActivityId != null && currentActivityListener != null) {
            activityGroupsRef.child(currentActivityId).removeEventListener(currentActivityListener);
        }
    }

    private void loadAllData() {
        Log.d("HomeActivity", "กำลังโหลดข้อมูลทั้งหมด...");
        loadUserProfileHeader(); // โหลดข้อมูลส่วนตัวที่ Header
        loadUserJoinedActivity(); // โหลดกิจกรรมที่เข้าร่วม
    }

    private void initFirebase() {
        rootRef = FirebaseDatabase.getInstance().getReference();
        usersRef = rootRef.child("Users");
        activityGroupsRef = rootRef.child("activity_groups");
        userActivitiesRef = rootRef.child("user_activities");
    }

    private void setupRecyclerView() {
        participantDataList = new ArrayList<>();
        participantCardAdapter = new ParticipantCardAdapter(this, participantDataList);
        // ใช้ LinearLayoutManager จาก binding โดยตรง
        binding.rvParticipants.setAdapter(participantCardAdapter);
        binding.rvParticipants.setNestedScrollingEnabled(false);
    }

    private void setupClickListeners() {
        binding.btnHome.setOnClickListener(v -> {});
        binding.btnActivities.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ChooseActivity.class)));

        // เปลี่ยนมาใช้ Launcher เพื่อเปิดหน้า EditProfile
        binding.btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, EditProfileActivity.class);
            editProfileLauncher.launch(intent);
        });

        binding.btnLeaveActivity.setOnClickListener(v -> {
            new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                    .setTitle("ยืนยันการออกจากกิจกรรม")
                    .setMessage("คุณแน่ใจหรือไม่ว่าต้องการออกจากกิจกรรมนี้?")
                    .setPositiveButton("ยืนยัน", (dialog, which) -> leaveActivity())
                    .setNegativeButton("ยกเลิก", null)
                    .show();
        });
    }

    private void leaveActivity() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null || currentActivityId == null || currentActivityId.isEmpty()) {
            Toast.makeText(this, "ไม่พบข้อมูลกิจกรรมที่จะออก", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();
        Map<String, Object> updates = new HashMap<>();
        updates.put("/user_activities/" + userId, null);
        updates.put("/activity_groups/" + currentActivityId + "/participants/" + userId, null);

        rootRef.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "ออกจากกิจกรรมแล้ว", Toast.LENGTH_SHORT).show();
                // ไม่ต้องเรียก loadAllData() ที่นี่ เพราะ onDataChange ของ userActivitiesRef จะทำงานเอง
            } else {
                Toast.makeText(this, "เกิดข้อผิดพลาดในการออกจากกิจกรรม", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadUserProfileHeader() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        usersRef.child(currentUser.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);
                    if (user == null) return;

                    // แสดงชื่อเล่นที่ Header
                    binding.tvNickname.setText(user.getNickname());
                    binding.tvAge.setText("อายุ: " + user.getAge());

                    // แสดงสถานะ/สาขา/อาชีพ
                    String statusText;
                    if ("Student".equals(user.getStatus())) {
                        statusText = "สาขา: " + (user.getMajor() != null ? user.getMajor() : "-");
                    } else if ("General Public".equals(user.getStatus())) {
                        statusText = "อาชีพ: " + (user.getOccupation() != null ? user.getOccupation() : "-");
                    } else {
                        statusText = "สถานะ: ไม่ระบุ";
                    }
                    binding.tvMajorOccupation.setText(statusText);

                    // โหลดรูปโปรไฟล์ด้วย Glide
                    Glide.with(HomeActivity.this)
                            .load(user.getImageUri())
                            .circleCrop()
                            .placeholder(R.drawable.baseline_account_circle_24)
                            .error(R.drawable.baseline_account_circle_24)
                            .into(binding.imgProfile);
                } else {
                    // ถ้าไม่มีโปรไฟล์เลย ให้ไปหน้าสร้างโปรไฟล์
                    startActivity(new Intent(HomeActivity.this, CreateProfileActivity.class));
                    finish();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(HomeActivity.this, "ไม่สามารถโหลดโปรไฟล์ได้", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadUserJoinedActivity() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        DatabaseReference userActivityRef = userActivitiesRef.child(currentUser.getUid());

        // ถอด Listener เก่าออกก่อนเสมอ
        if (userActivityListener != null) {
            userActivityRef.removeEventListener(userActivityListener);
        }

        userActivityListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                removeListeners(); // ถอด listener เก่าของ activity ออกก่อนเริ่มใหม่

                if (snapshot.exists() && snapshot.getValue() instanceof String) {
                    currentActivityId = snapshot.getValue(String.class);
                    if (currentActivityId != null && !currentActivityId.isEmpty()) {
                        Log.d("HomeActivity", "กำลังโหลดกิจกรรม: " + currentActivityId);
                        loadActivityGroupAndParticipants(currentActivityId);
                    } else {
                        showEmptyState();
                    }
                } else {
                    showEmptyState();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeActivity", "Cannot load user activity", error.toException());
                showEmptyState();
            }
        };
        userActivityRef.addValueEventListener(userActivityListener);
    }

    private void showEmptyState() {
        currentActivityId = null; // เคลียร์ ID กิจกรรมปัจจุบัน
        binding.tvWelcomeHome.setVisibility(View.VISIBLE);
        binding.activityScrollView.setVisibility(View.GONE);
        participantDataList.clear(); // เคลียร์รายชื่อคนเก่า
        participantCardAdapter.notifyDataSetChanged();
    }

    private void showActivityState() {
        binding.tvWelcomeHome.setVisibility(View.GONE);
        binding.activityScrollView.setVisibility(View.VISIBLE);
    }

    private void loadActivityGroupAndParticipants(final String activityGroupId) {
        DatabaseReference activityRef = activityGroupsRef.child(activityGroupId);

        // ถอด Listener เก่าของ activity ออกก่อน
        if (currentActivityListener != null) {
            activityRef.removeEventListener(currentActivityListener);
        }

        currentActivityListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    showEmptyState();
                    return;
                }

                showActivityState();

                String stadiumName = snapshot.child("stadiumName").getValue(String.class);
                String activityName = snapshot.child("activityName").getValue(String.class);
                String stadiumImageName = snapshot.child("stadiumImageName").getValue(String.class);
                String activityDate = snapshot.child("activityDate").getValue(String.class);

                binding.tvSelectedStadiumName.setText(stadiumName);
                if (stadiumImageName != null) {
                    int imageResId = getResources().getIdentifier(stadiumImageName, "drawable", getPackageName());
                    binding.imgSelectedStadium.setImageResource(imageResId != 0 ? imageResId : R.drawable.logomain);
                }

                DataSnapshot participantsNode = snapshot.child("participants");
                if (!participantsNode.exists() || !participantsNode.hasChildren()) {
                    binding.btnLeaveActivity.setVisibility(View.VISIBLE);
                    participantDataList.clear();
                    participantCardAdapter.notifyDataSetChanged();
                    return;
                }

                binding.btnLeaveActivity.setVisibility(View.VISIBLE);

                List<DataSnapshot> sortedParticipantSnapshots = new ArrayList<>();
                for (DataSnapshot participantSnap : participantsNode.getChildren()) {
                    sortedParticipantSnapshots.add(participantSnap);
                }

                Collections.sort(sortedParticipantSnapshots, Comparator.comparing(snap -> {
                    String time = snap.child("selectedTime").getValue(String.class);
                    return time != null ? time : "";
                }));

                int participantCount = sortedParticipantSnapshots.size();
                final Map<String, User> loadedUsers = new HashMap<>();
                final CountDownLatch latch = new CountDownLatch(participantCount);

                for (DataSnapshot participantSnap : sortedParticipantSnapshots) {
                    String userId = participantSnap.getKey();
                    if (userId == null) {
                        latch.countDown();
                        continue;
                    }
                    usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot userSnapshot) {
                            if (userSnapshot.exists()) {
                                User user = userSnapshot.getValue(User.class);
                                if (user != null) {
                                    user.setUid(userSnapshot.getKey());
                                    loadedUsers.put(userId, user);
                                }
                            }
                            latch.countDown();
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            latch.countDown();
                        }
                    });
                }

                new Thread(() -> {
                    try {
                        latch.await();
                        runOnUiThread(() -> {
                            participantDataList.clear();
                            for (DataSnapshot finalSnap : sortedParticipantSnapshots) {
                                String userId = finalSnap.getKey();
                                if (userId != null && loadedUsers.containsKey(userId)) {
                                    User user = loadedUsers.get(userId);
                                    String selectedTime = finalSnap.child("selectedTime").getValue(String.class);
                                    String comment = finalSnap.child("comment").getValue(String.class);

                                    // **[จุดสำคัญ]** ใช้วิธี Setter ที่ปลอดภัย
                                    ParticipantData participant = new ParticipantData();
                                    participant.setStadiumName(stadiumName);
                                    participant.setActivityName(activityName);
                                    participant.setActivityDate(activityDate);
                                    participant.setStadiumImageName(stadiumImageName);
                                    participant.setUser(user); // ส่ง User object ที่มีข้อมูลครบถ้วน
                                    participant.setSelectedTime(selectedTime);
                                    participant.setComment(comment);
                                    participant.setActivityId(activityGroupId);

                                    participantDataList.add(participant);
                                }
                            }
                            participantCardAdapter.notifyDataSetChanged();
                        });
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        Log.e("HomeActivity", "Latch await interrupted", e);
                    }
                }).start();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeActivity", "Cannot load activity group", error.toException());
                showEmptyState();
            }
        };
        activityRef.addValueEventListener(currentActivityListener);
    }

    private void goToLoginActivity() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
