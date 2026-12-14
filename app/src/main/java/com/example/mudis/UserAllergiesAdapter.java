package com.example.mudis;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * RecyclerView adapter for displaying a list of user allergies.
 * Provides a layout for each allergy item and handles delete operations.
 */
public class UserAllergiesAdapter extends RecyclerView.Adapter<UserAllergiesAdapter.ViewHolder> {
    private List<String> userAllergies; // List of user allergies
    private final OnDeleteListener deleteListener; // Listener for delete operations

    /**
     * Interface definition for a callback to be invoked when an allergen is requested to be deleted.
     */
    public interface OnDeleteListener {
        void onDelete(String allergen);
    }

    /**
     * Constructs a new UserAllergiesAdapter.
     *
     * @param userAllergies  The list of allergens to display.
     * @param deleteListener The listener for delete actions.
     */
    public UserAllergiesAdapter(List<String> userAllergies, OnDeleteListener deleteListener) {
        this.userAllergies = userAllergies;
        this.deleteListener = deleteListener;
    }

    /**
     * Called when RecyclerView needs a new {@link ViewHolder} of the given type to represent
     * an item.
     *
     * @param parent The ViewGroup into which the new View will be added after it is bound to
     *               an adapter position.
     * @param viewType The view type of the new View.
     * @return A new ViewHolder that holds a View of the given view type.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user_allergy, parent, false);
        return new ViewHolder(view);
    }

    /**
     * Called by RecyclerView to display the data at the specified position. This method updates the
     * contents of the {@link ViewHolder#itemView} to reflect the item at the given position.
     * It also sets up the click listener for the delete icon to handle allergen removal.
     *
     * @param holder The ViewHolder which should be updated to represent the contents of the
     *               item at the given position in the data set.
     * @param position The position of the item within the adapter's data set.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String allergen = userAllergies.get(position);
        holder.tvAllergen.setText(allergen);

        // Handle Delete Click
        holder.ivDelete.setOnClickListener(v -> {
            AlertDialog dialog = new AlertDialog.Builder(holder.itemView.getContext())
                    .setTitle("Delete Allergen")
                    .setMessage("Are you sure you want to delete \"" + allergen + "\" from your list?")
                    .setPositiveButton("Yes", (dialogInterface, which) -> {
                        deleteListener.onDelete(allergen);
                    })
                    .setNegativeButton("No", null)
                    .create(); // Create the dialog first

            // Customize the button colors
            dialog.setOnShowListener(dialogInterface -> {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                        .setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red));
            });

            dialog.show(); // Then show it
        });

    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     *
     * @return The total number of items in this adapter.
     */
    @Override
    public int getItemCount() {
        return userAllergies.size();
    }

    /**
     * Provides a reference to the views for each data item.
     * This class represents a single row in the RecyclerView.
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvAllergen; // Text view for displaying allergen name
        ImageView ivDelete; // Image view for deleting allergen

        /**
         * Constructs a new ViewHolder instance.
         *
         * @param itemView The view for the individual list item.
         */
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAllergen = itemView.findViewById(R.id.tv_allergen_name);
            ivDelete = itemView.findViewById(R.id.iv_delete_allergen);
        }
    }
}
