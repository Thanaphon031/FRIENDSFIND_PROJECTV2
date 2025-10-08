package com.example.appfiendsfind;

/**
 * คลาสนี้เป็น Model สำหรับเก็บข้อมูลของผู้เข้าร่วมกิจกรรมแต่ละคน
 * ที่จะแสดงผลใน Card บนหน้า HomeActivity
 * ถูกออกแบบมาให้ใช้กับ Firebase Realtime Database
 */
public class ParticipantData {

    // --- Fields (ตัวแปรสำหรับเก็บข้อมูล) ---
    private String stadiumName;
    private String activityName;
    private String activityDate;
    private String selectedTime;
    private User user;
    private String stadiumImageName;
    private String comment;
    private String activityId;

    /**
     * Constructor ว่าง (Empty Constructor)
     * *** จำเป็นอย่างยิ่ง *** สำหรับ Firebase ในการแปลงข้อมูลจาก DataSnapshot มาเป็น Object
     */
    public ParticipantData() {
    }

    // --- Getter Methods (สำหรับให้ Adapter ดึงข้อมูลไปใช้) ---

    public String getStadiumName() {
        return stadiumName;
    }

    public String getActivityName() {
        return activityName;
    }

    public String getActivityDate() {
        return activityDate;
    }

    public String getSelectedTime() {
        return selectedTime;
    }

    public User getUser() {
        return user;
    }

    public String getStadiumImageName() {
        return stadiumImageName;
    }

    public String getComment() {
        return comment;
    }

    public String getActivityId() {
        return activityId;
    }


    // --- Setter Methods (สำหรับให้ HomeActivity ใช้ในการตั้งค่าข้อมูล) ---

    public void setStadiumName(String stadiumName) {
        this.stadiumName = stadiumName;
    }

    public void setActivityName(String activityName) {
        this.activityName = activityName;
    }

    public void setActivityDate(String activityDate) {
        this.activityDate = activityDate;
    }

    public void setSelectedTime(String selectedTime) {
        this.selectedTime = selectedTime;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public void setStadiumImageName(String stadiumImageName) {
        this.stadiumImageName = stadiumImageName;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public void setActivityId(String activityId) {
        this.activityId = activityId;
    }
}
