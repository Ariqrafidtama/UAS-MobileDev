package com.example.laporwarga2;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "reports",
        foreignKeys = @ForeignKey(
                entity = UserEntity.class,
                parentColumns = "id",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = "userId")
        }
)
public class ReportModel implements Parcelable {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private int userId;

    private String category;
    private String description;

    /*
     * URI foto lokal yang dihasilkan oleh kamera.
     */
    private String imageUri;

    /*
     * Field ini tetap dipertahankan agar struktur RoomDB lama
     * tidak rusak. Pada versi lokal nilainya akan dikosongkan.
     */
    private String cloudImageUrl;

    private String latitude;
    private String longitude;
    private String address;
    private String date;
    private String status;

    public ReportModel(
            int id,
            int userId,
            String category,
            String description,
            String imageUri,
            String cloudImageUrl,
            String latitude,
            String longitude,
            String address,
            String date,
            String status
    ) {
        this.id = id;
        this.userId = userId;
        this.category = category;
        this.description = description;
        this.imageUri = imageUri;
        this.cloudImageUrl = cloudImageUrl;
        this.latitude = latitude;
        this.longitude = longitude;
        this.address = address;
        this.date = date;
        this.status = status;
    }

    @Ignore
    public ReportModel(
            int userId,
            String category,
            String description,
            String imageUri,
            String latitude,
            String longitude,
            String address,
            String date,
            String status
    ) {
        this(
                0,
                userId,
                category,
                description,
                imageUri,
                "",
                latitude,
                longitude,
                address,
                date,
                status
        );
    }

    @Ignore
    protected ReportModel(Parcel in) {
        id = in.readInt();
        userId = in.readInt();
        category = in.readString();
        description = in.readString();
        imageUri = in.readString();
        cloudImageUrl = in.readString();
        latitude = in.readString();
        longitude = in.readString();
        address = in.readString();
        date = in.readString();
        status = in.readString();
    }

    public static final Creator<ReportModel> CREATOR =
            new Creator<ReportModel>() {
                @Override
                public ReportModel createFromParcel(Parcel in) {
                    return new ReportModel(in);
                }

                @Override
                public ReportModel[] newArray(int size) {
                    return new ReportModel[size];
                }
            };

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUri() {
        return imageUri;
    }

    public void setImageUri(String imageUri) {
        this.imageUri = imageUri;
    }

    public String getCloudImageUrl() {
        return cloudImageUrl;
    }

    public void setCloudImageUrl(String cloudImageUrl) {
        this.cloudImageUrl = cloudImageUrl;
    }

    public String getLatitude() {
        return latitude;
    }

    public void setLatitude(String latitude) {
        this.latitude = latitude;
    }

    public String getLongitude() {
        return longitude;
    }

    public void setLongitude(String longitude) {
        this.longitude = longitude;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(
            @NonNull Parcel dest,
            int flags
    ) {
        dest.writeInt(id);
        dest.writeInt(userId);
        dest.writeString(category);
        dest.writeString(description);
        dest.writeString(imageUri);
        dest.writeString(cloudImageUrl);
        dest.writeString(latitude);
        dest.writeString(longitude);
        dest.writeString(address);
        dest.writeString(date);
        dest.writeString(status);
    }
}