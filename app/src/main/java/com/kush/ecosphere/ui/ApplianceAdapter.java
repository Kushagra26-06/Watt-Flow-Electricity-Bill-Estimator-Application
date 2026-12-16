package com.kush.ecosphere.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.kush.ecosphere.R;
import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.model.ApplianceItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for household electrical appliances and their monthly share.
 */
public class ApplianceAdapter extends RecyclerView.Adapter<ApplianceAdapter.ViewHolder> {

    public interface OnDeleteListener {
        void onDelete(ApplianceItem item);
    }

    private final List<ApplianceItem> items = new ArrayList<>();
    private final OnDeleteListener deleteListener;
    private double totalMonthlyKwh = 1.0;
    private double ratePerUnit = 6.0;

    public ApplianceAdapter(OnDeleteListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void submitList(List<ApplianceItem> newItems, double totalKwh, double rate) {
        items.clear();
        items.addAll(newItems);
        this.totalMonthlyKwh = Math.max(0.1, totalKwh);
        this.ratePerUnit = rate;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_appliance, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ApplianceItem item = items.get(position);
        double monthlyKwh = item.getMonthlyKwh();
        double monthlyCost = BillCalculator.calculateEnergyCharge(monthlyKwh, ratePerUnit);
        int sharePct = (int) Math.min(100, Math.round((monthlyKwh / totalMonthlyKwh) * 100.0));

        holder.tvName.setText(item.getName());
        holder.tvSpecs.setText(String.format(
                Locale.getDefault(),
                "%sW × %d • %s hrs/day",
                BillCalculator.formatUnits(item.getWattage()),
                item.getQuantity(),
                BillCalculator.formatUnits(item.getHoursPerDay())
        ));
        holder.tvCost.setText(BillCalculator.formatRupees(monthlyCost));
        holder.tvKwh.setText(String.format(
                Locale.getDefault(),
                "%s kWh/mo",
                BillCalculator.formatUnits(monthlyKwh)
        ));
        holder.progressShare.setProgress(sharePct);
        holder.tvShare.setText(String.format(Locale.getDefault(), "%d%%", sharePct));
        holder.btnDelete.setOnClickListener(v -> deleteListener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvSpecs;
        final TextView tvCost;
        final TextView tvKwh;
        final LinearProgressIndicator progressShare;
        final TextView tvShare;
        final ImageButton btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvApplianceName);
            tvSpecs = itemView.findViewById(R.id.tvApplianceSpecs);
            tvCost = itemView.findViewById(R.id.tvApplianceCost);
            tvKwh = itemView.findViewById(R.id.tvApplianceKwh);
            progressShare = itemView.findViewById(R.id.progressApplianceShare);
            tvShare = itemView.findViewById(R.id.tvApplianceShare);
            btnDelete = itemView.findViewById(R.id.btnDeleteAppliance);
        }
    }
}
