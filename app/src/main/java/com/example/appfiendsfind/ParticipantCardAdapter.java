package com.example.appfiendsfind;

import android.content.Context;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class ParticipantCardAdapter extends RecyclerView.Adapter<ParticipantCardAdapter.CardViewHolder> {

    private final Context context;
    private final List<ParticipantData> participantDataList;

    public ParticipantCardAdapter(Context context, List<ParticipantData> participantDataList) {
        this.context = context;
        this.participantDataList = participantDataList;
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_activity_participant_card, parent, false);
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        ParticipantData data = participantDataList.get(position);
        if (data == null) return; // ป้องกัน data เป็น null

        User user = data.getUser();
        if (user == null) {
            // ถ้า User object ไม่มีข้อมูล ให้หยุดทำงานทันที ป้องกันแอปแครช
            return;
        }

        // --- [ปรับปรุง] ตั้งค่าข้อมูล User พร้อมป้องกันค่า Null ---
        holder.tvNicknameInCard.setText(user.getNickname() != null ? user.getNickname() : "ไม่พบชื่อ");
        holder.tvAgeInCard.setText("อายุ: " + (user.getAge() != null ? user.getAge() : "-"));

        String majorOrOccupation;
        if ("Student".equals(user.getStatus())) {
            majorOrOccupation = "สาขา: " + (user.getMajor() != null && !user.getMajor().isEmpty() ? user.getMajor() : "-");
        } else if ("General Public".equals(user.getStatus())) {
            majorOrOccupation = "อาชีพ: " + (user.getOccupation() != null && !user.getOccupation().isEmpty() ? user.getOccupation() : "-");
        } else {
            majorOrOccupation = "สถานะ: ไม่ระบุ";
        }
        holder.tvMajorInCard.setText(majorOrOccupation);

        // ส่วนการโหลดรูปโปรไฟล์ (โค้ดส่วนนี้ดีอยู่แล้ว)
        if (user.getImageUri() != null && !user.getImageUri().isEmpty()) {
            Glide.with(context)
                    .load(user.getImageUri())
                    .circleCrop()
                    .placeholder(R.drawable.baseline_account_circle_24)
                    .error(R.drawable.baseline_account_circle_24)
                    .into(holder.imgProfileInCard);
        } else {
            holder.imgProfileInCard.setImageResource(R.drawable.baseline_account_circle_24);
        }

        // --- ส่วนอื่นๆ ทำงานตามปกติ ---
        holder.tvActivityNameInCard.setText(data.getActivityName());
        holder.tvDateInCard.setText(data.getActivityDate());
        holder.tvTimeInCard.setText(data.getSelectedTime());

        // --- [ปรับปรุง] ส่วนจัดการคอมเมนต์และปุ่มแก้ไข ---
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            holder.ivEditComment.setVisibility(View.GONE); // ถ้าไม่มี user login ให้ซ่อนปุ่มแก้ไข
            return;
        }
        String currentUserId = currentUser.getUid();
        String participantUserId = user.getUid();
        String comment = data.getComment();

        holder.ivEditComment.setOnClickListener(null); // เคลียร์ listener เก่า

        boolean isCurrentUserCard = currentUserId.equals(participantUserId);

        if (isCurrentUserCard) {
            holder.ivEditComment.setVisibility(View.VISIBLE);
            holder.ivEditComment.setOnClickListener(v -> showEditCommentDialog(data, position));
        } else {
            holder.ivEditComment.setVisibility(View.GONE);
        }

        if (comment != null && !comment.trim().isEmpty()) {
            holder.tvParticipantComment.setVisibility(View.VISIBLE);
            holder.tvParticipantComment.setText("“" + comment + "”");
        } else {
            holder.tvParticipantComment.setVisibility(View.GONE);
        }
    }

    private void showEditCommentDialog(ParticipantData participantData, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context, R.style.AlertDialogTheme);
        builder.setTitle("แก้ไขข้อความ");

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_comment, null);
        final EditText input = dialogView.findViewById(R.id.et_dialog_comment_input);

        input.setText(participantData.getComment());
        builder.setView(dialogView);

        builder.setPositiveButton("บันทึก", (dialog, which) -> {
            String newComment = input.getText().toString().trim();
            updateCommentInFirebase(participantData, newComment, position);
        });

        builder.setNegativeButton("ยกเลิก", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void updateCommentInFirebase(ParticipantData participantData, String newComment, int position) {
        String activityId = participantData.getActivityId();
        // [ปรับปรุง] ตรวจสอบ User object ก่อนเรียก getUid()
        if (activityId == null || participantData.getUser() == null || participantData.getUser().getUid() == null) {
            Toast.makeText(context, "ข้อมูลไม่สมบูรณ์ ไม่สามารถอัปเดตได้", Toast.LENGTH_SHORT).show();
            return;
        }
        String userId = participantData.getUser().getUid();

        DatabaseReference commentRef = FirebaseDatabase.getInstance().getReference()
                .child("activity_groups")
                .child(activityId)
                .child("participants")
                .child(userId)
                .child("comment");

        commentRef.setValue(newComment).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(context, "อัปเดตข้อความแล้ว", Toast.LENGTH_SHORT).show();
                participantData.setComment(newComment);
                notifyItemChanged(position);
            } else {
                Toast.makeText(context, "เกิดข้อผิดพลาดในการอัปเดต", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return participantDataList != null ? participantDataList.size() : 0; // [ปรับปรุง] ป้องกัน list เป็น null
    }

    public static class CardViewHolder extends RecyclerView.ViewHolder {
        TextView tvNicknameInCard, tvAgeInCard, tvMajorInCard;
        TextView tvActivityNameInCard, tvDateInCard, tvTimeInCard;
        ShapeableImageView imgProfileInCard;
        TextView tvParticipantComment;
        ImageView ivEditComment;

        public CardViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNicknameInCard = itemView.findViewById(R.id.tvNicknameInCard);
            tvAgeInCard = itemView.findViewById(R.id.tvAgeInCard);
            tvMajorInCard = itemView.findViewById(R.id.tvMajorInCard);
            tvActivityNameInCard = itemView.findViewById(R.id.tvActivityNameInCard);
            tvDateInCard = itemView.findViewById(R.id.tvDateInCard);
            tvTimeInCard = itemView.findViewById(R.id.tvTimeInCard);
            imgProfileInCard = itemView.findViewById(R.id.imgProfileInCard);
            tvParticipantComment = itemView.findViewById(R.id.tv_participant_comment);
            ivEditComment = itemView.findViewById(R.id.iv_edit_comment);
        }
    }
}

