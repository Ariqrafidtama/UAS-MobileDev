package com.example.laporwarga2;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class ReportAdapter
        extends RecyclerView.Adapter<ReportAdapter.ReportViewHolder> {

    public interface OnReportClickListener {
        void onReportClick(ReportModel report);
    }

    public interface OnReportDeleteListener {
        void onReportDelete(ReportModel report);
    }

    private final List<ReportModel> reports;
    private final OnReportClickListener clickListener;
    private final OnReportDeleteListener deleteListener;

    public ReportAdapter(
            List<ReportModel> reports,
            OnReportClickListener clickListener,
            OnReportDeleteListener deleteListener
    ) {
        this.reports = reports;
        this.clickListener = clickListener;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_report,
                        parent,
                        false
                );

        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ReportViewHolder holder,
            int position
    ) {
        ReportModel report = reports.get(position);

        holder.txtItemCategory.setText(
                safeText(
                        report.getCategory(),
                        "Kategori tidak tersedia"
                )
        );

        holder.txtItemStatus.setText(
                safeText(
                        report.getStatus(),
                        "Tersimpan Lokal"
                )
        );

        holder.txtItemAddress.setText(
                safeText(
                        report.getAddress(),
                        "Alamat tidak tersedia"
                )
        );

        holder.txtItemDate.setText(
                safeText(
                        report.getDate(),
                        "Tanggal tidak tersedia"
                )
        );

        holder.txtItemDescription.setText(
                safeText(
                        report.getDescription(),
                        "Tidak ada keterangan"
                )
        );

        showLocalImage(
                holder.imgItemReport,
                report.getImageUri()
        );

        applyItemTheme(
                holder,
                report
        );

        holder.itemReportCard.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onReportClick(report);
            }
        });

        holder.btnDeleteReport.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onReportDelete(report);
            }
        });
    }

    private void showLocalImage(
            ImageView imageView,
            String imageUri
    ) {
        imageView.setImageResource(
                android.R.drawable.ic_menu_report_image
        );

        if (imageUri == null || imageUri.trim().isEmpty()) {
            return;
        }

        try {
            Uri uri = Uri.parse(imageUri);

            if ("file".equalsIgnoreCase(uri.getScheme())) {
                File file = new File(uri.getPath());

                if (!file.exists()) {
                    return;
                }
            }

            imageView.setImageURI(null);
            imageView.setImageURI(uri);

        } catch (Exception ignored) {
            imageView.setImageResource(
                    android.R.drawable.ic_menu_report_image
            );
        }
    }

    private void applyItemTheme(
            ReportViewHolder holder,
            ReportModel report
    ) {
        Context context = holder.itemView.getContext();

        boolean isDark =
                ThemeHelper.isDarkMode(context);

        int surfaceColor =
                ContextCompat.getColor(
                        context,
                        isDark
                                ? R.color.theme_dark_surface
                                : R.color.theme_light_surface
                );

        int borderColor =
                ContextCompat.getColor(
                        context,
                        isDark
                                ? R.color.theme_dark_border
                                : R.color.theme_light_border
                );

        int textMainColor =
                ContextCompat.getColor(
                        context,
                        isDark
                                ? R.color.theme_dark_text_main
                                : R.color.theme_light_text_main
                );

        int textSecondColor =
                ContextCompat.getColor(
                        context,
                        isDark
                                ? R.color.theme_dark_text_second
                                : R.color.theme_light_text_second
                );

        int accentColor =
                ContextCompat.getColor(
                        context,
                        isDark
                                ? R.color.theme_dark_accent
                                : R.color.theme_light_accent
                );

        holder.itemReportCard.setCardBackgroundColor(
                surfaceColor
        );

        holder.itemReportCard.setStrokeColor(
                borderColor
        );

        holder.txtItemCategory.setTextColor(
                textMainColor
        );

        holder.txtItemAddress.setTextColor(
                textSecondColor
        );

        holder.txtItemDate.setTextColor(
                textSecondColor
        );

        holder.txtItemDescription.setTextColor(
                textSecondColor
        );

        holder.btnDeleteReport.setIconTint(
                ColorStateList.valueOf(accentColor)
        );

        String status = safeText(
                report.getStatus(),
                ""
        ).toLowerCase(Locale.ROOT);

        int statusBackgroundColor;

        if (status.contains("selesai")) {
            statusBackgroundColor =
                    Color.parseColor("#DCFCE7");

            holder.txtItemStatus.setTextColor(
                    Color.parseColor("#166534")
            );

        } else if (status.contains("proses")) {
            statusBackgroundColor =
                    Color.parseColor("#FEF3C7");

            holder.txtItemStatus.setTextColor(
                    Color.parseColor("#92400E")
            );

        } else {
            statusBackgroundColor =
                    isDark
                            ? Color.parseColor("#123C2D")
                            : Color.parseColor("#DCFCE7");

            holder.txtItemStatus.setTextColor(
                    isDark
                            ? Color.parseColor("#6EE7B7")
                            : Color.parseColor("#166534")
            );
        }

        holder.txtItemStatus.setBackgroundTintList(
                ColorStateList.valueOf(
                        statusBackgroundColor
                )
        );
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

    @Override
    public int getItemCount() {
        return reports == null ? 0 : reports.size();
    }

    public static class ReportViewHolder
            extends RecyclerView.ViewHolder {

        MaterialCardView itemReportCard;

        ImageView imgItemReport;

        TextView txtItemCategory;
        TextView txtItemStatus;
        TextView txtItemAddress;
        TextView txtItemDate;
        TextView txtItemDescription;

        MaterialButton btnDeleteReport;

        public ReportViewHolder(
                @NonNull View itemView
        ) {
            super(itemView);

            itemReportCard =
                    itemView.findViewById(
                            R.id.itemReportCard
                    );

            imgItemReport =
                    itemView.findViewById(
                            R.id.imgItemReport
                    );

            txtItemCategory =
                    itemView.findViewById(
                            R.id.txtItemCategory
                    );

            txtItemStatus =
                    itemView.findViewById(
                            R.id.txtItemStatus
                    );

            txtItemAddress =
                    itemView.findViewById(
                            R.id.txtItemAddress
                    );

            txtItemDate =
                    itemView.findViewById(
                            R.id.txtItemDate
                    );

            txtItemDescription =
                    itemView.findViewById(
                            R.id.txtItemDescription
                    );

            btnDeleteReport =
                    itemView.findViewById(
                            R.id.btnDeleteReport
                    );
        }
    }
}