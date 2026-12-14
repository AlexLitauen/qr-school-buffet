package com.example.mudis;

import static androidx.core.content.ContentProviderCompat.requireContext;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Objects;

/**
 * Adapter for displaying a list of complaints in a RecyclerView.
 * This adapter binds Complaint data to the views within each item in the list.
 */
public class MyComplaintsAdapter extends RecyclerView.Adapter<MyComplaintsAdapter.ComplaintViewHolder> {

    private List<Complaint> complaints; // List of complaints to display
    private Context context; // Context in which the adapter is used

    /**
     * Constructs a new {@code MyComplaintsAdapter}.
     *
     * @param complaints The list of {@link Complaint} objects to display.
     * @param context    The context.
     */
    public MyComplaintsAdapter(List<Complaint> complaints, Context context) {
        this.complaints = complaints;
        this.context = context;
    }

    /**
     * Inflates the layout for a single complaint item and creates a new ViewHolder.
     *
     * @param parent The ViewGroup that will contain the new View.
     * @param viewType The type of the view.
     * @return A new ComplaintViewHolder instance.
     */
    @NonNull
    @Override
    public ComplaintViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.complaint_item, parent, false);
        return new ComplaintViewHolder(view);
    }

    /**
     * Called by RecyclerView to display the data at the specified position. This method should
     * update the contents of the {@link ComplaintViewHolder#itemView} to reflect the item at the given
     * position.
     *
     * @param holder   The ViewHolder which should be updated to represent the contents of the
     *                 item at the given position in the data set.
     * @param position The position of the item within the adapter's data set.
     */
    @Override
    public void onBindViewHolder(@NonNull ComplaintViewHolder holder, int position) {
        Complaint complaint = complaints.get(position);

        // Set title, relevance, and snippet
        holder.tvComplaintTitle.setText(complaint.getTitle());
        holder.tvComplaintRelevance.setText(complaint.getType());
        holder.tvComplaintSnippet.setText(complaint.getText());
        holder.ivComplaintThumbnail.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.red), PorterDuff.Mode.SRC_IN);

        // Set thumbnail image
        if (complaint.getPhotoUrl() != null) {
            Glide.with(context)
                    .load(complaint.getPhotoUrl())
                    .placeholder(R.drawable.iv_no_burger)
                    .into(holder.ivComplaintThumbnail);
            holder.ivComplaintThumbnail.clearColorFilter();
        } else {
            holder.ivComplaintThumbnail.setImageResource(R.drawable.iv_no_burger);
        }

        // Set answer status
        if (!Objects.equals(complaint.getAnswer(), "No answer yet...")) {
            holder.ivAnswerStatusDot.setVisibility(View.VISIBLE);
            holder.tvComplaintAnswerStatus.setText("Answered!");
            holder.tvComplaintAnswerStatus.setTextColor(ContextCompat.getColor(context, R.color.red));
        } else {
            holder.ivAnswerStatusDot.setVisibility(View.GONE);
            holder.tvComplaintAnswerStatus.setText("No Answer");
            holder.tvComplaintAnswerStatus.setTextColor(ContextCompat.getColor(context, R.color.payne_gray));
        }
        
        // Set popup with text and answer
        holder.itemView.setOnClickListener(v -> showComplaintDetailsDialog(v.getContext(), complaint));
    }

    /**
     * Displays a dialog with the details of a specific complaint.
     * This includes the complaint's title, text, answer, and an optional image.
     *
     * @param context The context used to create and show the dialog.
     * @param complaint The {@link Complaint} object whose details are to be displayed.
     */
    private void showComplaintDetailsDialog(Context context, Complaint complaint) {
        // Create the dialog
        Dialog dialog = new Dialog(context);
        dialog.setContentView(R.layout.popup_complaint_details);

        // Initialize views
        ImageView ivClosePopup = dialog.findViewById(R.id.btClosePopup);
        TextView tvComplaintTitle = dialog.findViewById(R.id.tvComplaintTitle);
        ImageView ivComplaintImage = dialog.findViewById(R.id.ivComplaintImage);
        TextView tvComplaintText = dialog.findViewById(R.id.tvComplaintText);
        TextView tvComplaintAnswer = dialog.findViewById(R.id.tvComplaintAnswer);

        // Set data
        tvComplaintTitle.setText(complaint.getTitle());
        tvComplaintText.setText(complaint.getText());
        tvComplaintAnswer.setText(complaint.getAnswer());

        // Load image if available
        if (complaint.getPhotoUrl() != null && !complaint.getPhotoUrl().isEmpty()) {
            Glide.with(context).load(complaint.getPhotoUrl()).into(ivComplaintImage);
        }

        // Close the popup on clicking the close button
        ivClosePopup.setOnClickListener(v -> dialog.dismiss());

        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        // Show the dialog
        dialog.show();
    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     *
     * @return The total number of items in this adapter.
     */
    @Override
    public int getItemCount() {
        return complaints.size();
    }

    /**
     * ViewHolder for the complaint item in the RecyclerView.
     * Holds references to the views within a single complaint item layout.
     */
    public static class ComplaintViewHolder extends RecyclerView.ViewHolder {

        ImageView ivComplaintThumbnail; // Thumbnail image of the complaint
        TextView tvComplaintTitle, tvComplaintRelevance, tvComplaintSnippet, tvComplaintAnswerStatus; // Text views for displaying complaint details
        View ivAnswerStatusDot; // Dot indicating the answer status

        /**
         * Constructs a new {@code ComplaintViewHolder}.
         *
         * @param itemView The view for a single complaint item.
         */
        public ComplaintViewHolder(@NonNull View itemView) {
            super(itemView);
            ivComplaintThumbnail = itemView.findViewById(R.id.ivComplaintThumbnail);
            tvComplaintTitle = itemView.findViewById(R.id.tvComplaintTitle);
            tvComplaintRelevance = itemView.findViewById(R.id.tvComplaintRelevance);
            tvComplaintSnippet = itemView.findViewById(R.id.tvComplaintSnippet);
            tvComplaintAnswerStatus = itemView.findViewById(R.id.tvComplaintAnswerStatus);
            ivAnswerStatusDot = itemView.findViewById(R.id.ivAnswerStatusDot);
        }
    }
}
