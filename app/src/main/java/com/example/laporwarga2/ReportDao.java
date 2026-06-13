package com.example.laporwarga2;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ReportDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insertReport(ReportModel report);

    @Update
    void updateReport(ReportModel report);

    @Delete
    void deleteReport(ReportModel report);

    @Query(
            "SELECT * FROM reports " +
                    "WHERE userId = :userId " +
                    "ORDER BY id DESC"
    )
    List<ReportModel> getReportsByUserId(int userId);

    @Query(
            "SELECT * FROM reports " +
                    "WHERE id = :reportId " +
                    "LIMIT 1"
    )
    ReportModel getReportById(int reportId);

    @Query(
            "SELECT COUNT(*) FROM reports " +
                    "WHERE userId = :userId"
    )
    int getReportCountByUserId(int userId);

    @Query(
            "UPDATE reports " +
                    "SET status = :status " +
                    "WHERE id = :reportId"
    )
    void updateReportStatus(
            int reportId,
            String status
    );

    @Query(
            "UPDATE reports " +
                    "SET cloudImageUrl = :cloudImageUrl, " +
                    "status = :status " +
                    "WHERE id = :reportId"
    )
    void updateCloudUploadResult(
            int reportId,
            String cloudImageUrl,
            String status
    );

    @Query(
            "DELETE FROM reports " +
                    "WHERE id = :reportId"
    )
    void deleteReportById(int reportId);

    @Query(
            "DELETE FROM reports " +
                    "WHERE userId = :userId"
    )
    void deleteReportsByUserId(int userId);

    @Query("DELETE FROM reports")
    void deleteAllReports();
}