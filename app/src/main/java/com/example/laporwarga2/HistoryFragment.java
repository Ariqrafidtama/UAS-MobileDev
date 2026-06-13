package com.example.laporwarga2;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class HistoryFragment extends Fragment {

    private View historyRoot;

    private TextView txtHistoryTitle;
    private TextView txtHistorySubtitle;
    private TextView txtEmptyHistory;

    private RecyclerView recyclerHistory;

    private View emptyHistoryContainer;
    private MaterialButton btnEmptyCreateReport;

    private LaporWargaDatabase database;
    private ReportAdapter reportAdapter;

    private final List<ReportModel> reportList =
            new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(
                R.layout.fragment_history,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        historyRoot = view;

        database = LaporWargaDatabase.getInstance(
                requireContext()
        );

        bindViews(view);
        setupRecyclerView();
        setupButtons();
        applyHistoryTheme();
        loadReports();
    }

    private void bindViews(View view) {
        txtHistoryTitle =
                view.findViewById(R.id.txtHistoryTitle);

        txtHistorySubtitle =
                view.findViewById(R.id.txtHistorySubtitle);

        txtEmptyHistory =
                view.findViewById(R.id.txtEmptyHistory);

        recyclerHistory =
                view.findViewById(R.id.recyclerHistory);

        emptyHistoryContainer =
                view.findViewById(R.id.emptyHistoryContainer);

        btnEmptyCreateReport =
                view.findViewById(R.id.btnEmptyCreateReport);
    }

    private void setupRecyclerView() {
        reportAdapter = new ReportAdapter(
                reportList,

                report -> {
                    Intent intent = new Intent(
                            requireContext(),
                            DetailReportActivity.class
                    );

                    intent.putExtra(
                            "report",
                            report
                    );

                    startActivity(intent);
                },

                this::showDeleteConfirmation
        );

        recyclerHistory.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        recyclerHistory.setHasFixedSize(true);
        recyclerHistory.setAdapter(reportAdapter);
    }

    private void setupButtons() {
        btnEmptyCreateReport.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity())
                        .openReportPage();
            }
        });
    }

    private int getLoggedUserId() {
        SharedPreferences preferences =
                requireContext().getSharedPreferences(
                        AppSession.PREF_NAME,
                        Context.MODE_PRIVATE
                );

        return preferences.getInt(
                AppSession.KEY_LOGGED_ACCOUNT_ID,
                -1
        );
    }

    private void loadReports() {
        int userId = getLoggedUserId();

        reportList.clear();

        if (userId != -1) {
            List<ReportModel> savedReports =
                    database
                            .reportDao()
                            .getReportsByUserId(userId);

            if (savedReports != null) {
                reportList.addAll(savedReports);
            }
        }

        reportAdapter.notifyDataSetChanged();

        txtHistorySubtitle.setText(
                reportList.size()
                        + " laporan tersimpan di perangkat"
        );

        if (reportList.isEmpty()) {
            recyclerHistory.setVisibility(View.GONE);
            emptyHistoryContainer.setVisibility(View.VISIBLE);
        } else {
            recyclerHistory.setVisibility(View.VISIBLE);
            emptyHistoryContainer.setVisibility(View.GONE);
        }
    }

    private void showDeleteConfirmation(
            ReportModel report
    ) {
        if (report == null) {
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Hapus Laporan")
                .setMessage(
                        "Apakah Anda yakin ingin menghapus laporan "
                                + safeText(
                                report.getCategory(),
                                "ini"
                        )
                                + " dari RoomDB?"
                )
                .setPositiveButton(
                        "Hapus",
                        (dialog, which) ->
                                deleteReport(report)
                )
                .setNegativeButton(
                        "Batal",
                        null
                )
                .show();
    }

    private void deleteReport(ReportModel report) {
        try {
            database
                    .reportDao()
                    .deleteReport(report);

            Toast.makeText(
                    requireContext(),
                    "Laporan berhasil dihapus.",
                    Toast.LENGTH_SHORT
            ).show();

            loadReports();

        } catch (Exception exception) {
            Toast.makeText(
                    requireContext(),
                    "Gagal menghapus laporan: "
                            + exception.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private String safeText(
            String value,
            String defaultValue
    ) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }

        return value;
    }

    private void applyHistoryTheme() {
        if (getContext() == null || historyRoot == null) {
            return;
        }

        boolean isDark =
                ThemeHelper.isDarkMode(requireContext());

        int backgroundColor =
                ContextCompat.getColor(
                        requireContext(),
                        isDark
                                ? R.color.theme_dark_bg
                                : R.color.theme_light_bg
                );

        int textMainColor =
                ContextCompat.getColor(
                        requireContext(),
                        isDark
                                ? R.color.theme_dark_text_main
                                : R.color.theme_light_text_main
                );

        int textSecondColor =
                ContextCompat.getColor(
                        requireContext(),
                        isDark
                                ? R.color.theme_dark_text_second
                                : R.color.theme_light_text_second
                );

        int accentColor =
                ContextCompat.getColor(
                        requireContext(),
                        isDark
                                ? R.color.theme_dark_accent
                                : R.color.theme_light_accent
                );

        historyRoot.setBackgroundColor(backgroundColor);
        txtHistoryTitle.setTextColor(textMainColor);
        txtHistorySubtitle.setTextColor(textSecondColor);
        txtEmptyHistory.setTextColor(textSecondColor);

        btnEmptyCreateReport.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        accentColor
                )
        );
    }

    @Override
    public void onResume() {
        super.onResume();

        if (reportAdapter != null) {
            loadReports();
        }

        applyHistoryTheme();
    }
}