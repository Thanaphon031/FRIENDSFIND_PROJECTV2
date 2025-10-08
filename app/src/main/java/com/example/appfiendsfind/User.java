package com.example.appfiendsfind;

public class User {
    // --- Fields (ตัวแปร) ---
    private String nickname;
    private String imageUri; // ชื่อที่ถูกต้องสำหรับ URL ของรูปภาพ
    private String age;
    private String status;
    private String major;
    private String occupation;
    private String gender;
    private String uid;
    private String email;
    private String username;

    /**
     * Constructor ว่าง (Empty constructor)
     * จำเป็นอย่างยิ่งสำหรับ Firebase Realtime Database เพื่อใช้ในการแปลง DataSnapshot เป็น Object
     */
    public User() {
    }

    /**
     * Constructor แบบเต็ม (เผื่อใช้ในอนาคต)
     */
    public User(String nickname, String imageUri, String age, String status, String major, String occupation, String gender, String uid, String email, String username) {
        this.nickname = nickname;
        this.imageUri = imageUri;
        this.age = age;
        this.status = status;
        this.major = major;
        this.occupation = occupation;
        this.gender = gender;
        this.uid = uid;
        this.email = email;
        this.username = username;
    }


    // --- Getter methods (สำหรับดึงข้อมูล) ---
    public String getNickname() {
        return nickname;
    }

    public String getImageUri() { // เมธอดสำหรับดึง URL รูปภาพ
        return imageUri;
    }

    public String getAge() {
        return age;
    }

    public String getStatus() {
        return status;
    }

    public String getMajor() {
        return major;
    }

    public String getOccupation() {
        return occupation;
    }

    public String getGender() {
        return gender;
    }

    public String getUid() {
        return uid;
    }

    public String getEmail() {
        return email;
    }

    public String getUsername() {
        return username;
    }


    // --- Setter methods (สำหรับตั้งค่า/เปลี่ยนแปลงข้อมูล) ---
    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public void setImageUri(String imageUri) { // เมธอดสำหรับตั้งค่า URL รูปภาพ
        this.imageUri = imageUri;
    }

    public void setAge(String age) {
        this.age = age;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
