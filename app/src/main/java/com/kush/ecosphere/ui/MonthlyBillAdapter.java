package com.kush.ecosphere.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kush.ecosphere.R;
import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.model.MonthlyBillRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for displaying saved monthly electricity bill records.
 */
public class MonthlyBillAdapter extends RecyclerView.Adapter<MonthlyBillAdapter.ViewHolder> {

    public interface OnDeleteClickListener {
        void onDelete(MonthlyBillRecord record);
    }

    private final List<MonthlyBillRecord> items = new ArrayList<>();
    private final OnDeleteClickListener deleteListener;

    public MonthlyBillAdapter(OnDeleteClickListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void submitList(List<MonthlyBillRecord> newItems) {
        items.clear();
        // Show most recent first in the list
        for (int i = newItems.size() - 1; i >= 0; i--) {
            items.add(newItems.get(i));
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_monthly_bill, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MonthlyBillRecord record = items.get(position);
        holder.tvMonthLabel.setText(record.getMonthLabel());
        holder.tvEstimateBadge.setVisibility(record.isEstimate() ? View.VISIBLE : View.GONE);
        holder.tvMonthDetails.setText(String.format(
                Locale.getDefault(),
                "%s kWh • %s/unit",
                BillCalculator.formatUnits(record.getUnitsKwh()),
                BillCalculator.formatRupees(record.getRatePerUnit())
        ));
        holder.tvMonthTotal.setText(BillCalculator.formatRupees(record.getTotalAmount()));
        holder.btnDeleteRecord.setOnClickListener(v -> deleteListener.onDelete(record));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvMonthLabel;
        final TextView tvEstimateBadge;
        final TextView tvMonthDetails;
        final TextView tvMonthTotal;
        final ImageButton btnDeleteRecord;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMonthLabel = itemView.findViewById(R.id.tvMonthLabel);
            tvEstimateBadge = itemView.findViewById(R.id.tvEstimateBadge);
            tvMonthDetails = itemView.findViewById(R.id.tvMonthDetails);
            tvMonthTotal = itemView.findViewById(R.id.tvMonthTotal);
            btnDeleteRecord = itemView.findViewById(R.id.btnDeleteRecord);
        }
    }
}
