package com.example.laporwarga2;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
        entities = {
                UserEntity.class,
                ReportModel.class
        },
        version = 2,
        exportSchema = false
)
public abstract class LaporWargaDatabase extends RoomDatabase {

    private static final String DATABASE_NAME =
            "lapor_warga_room_database.db";

    private static volatile LaporWargaDatabase instance;

    public abstract UserDao userDao();

    public abstract ReportDao reportDao();

    public static LaporWargaDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (LaporWargaDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    LaporWargaDatabase.class,
                                    DATABASE_NAME
                            )
                            /*
                             * Dipertahankan agar kode project saat ini
                             * tetap dapat melakukan query sederhana.
                             */
                            .allowMainThreadQueries()

                            /*
                             * Untuk project tugas. Jika struktur database
                             * berbeda dari versi sebelumnya, database akan
                             * dibuat ulang secara otomatis.
                             */
                            .fallbackToDestructiveMigration()

                            .build();
                }
            }
        }

        return instance;
    }
}