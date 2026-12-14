package com.example.mudis;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * RecyclerView adapter for displaying a list of available allergies.
 * This adapter manages the data and provides views for each allergy item.
 */
public class AvailableAllergiesAdapter extends RecyclerView.Adapter<AvailableAllergiesAdapter.ViewHolder> {

    private List<String> availableAllergies; // List of available allergies to display
    private OnAllergenClickListener listener; // Listener to handle allergen click events

    /**
     * Interface for handling clicks on available allergens.
     */
    public interface OnAllergenClickListener {
        void onAddAllergen(String allergen);
    }

    /**
     * Constructs a new AvailableAllergiesAdapter.
     *
     * @param availableAllergies The list of available allergies to display.
     * @param listener           The listener to handle allergen click events.
     */
    public AvailableAllergiesAdapter(List<String> availableAllergies, OnAllergenClickListener listener) {
        this.availableAllergies = availableAllergies;
        this.listener = listener;
    }

    /**
     * Called when RecyclerView needs a new {@link ViewHolder} of the given type to represent
     * an item.
     *
     * @param parent   The ViewGroup into which the new View will be added after it is bound to
     *                 an adapter position.
     * @param viewType The view type of the new View.
     * @return A new ViewHolder that holds a View of the given view type.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_available_allergy, parent, false);
        return new ViewHolder(view);
    }

    /**
     * Called by RecyclerView to display the data at the specified position.
     * This method updates the contents of the {@link ViewHolder#itemView}
     * to reflect the item at the given position.
     *
     * @param holder The {@link ViewHolder} which should be updated to represent the contents of the item at the given position in the data set.
     * @param position The position of the item within the adapter's data set.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String allergen = availableAllergies.get(position);
        holder.bind(allergen);
    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     *
     * @return The total number of items in this adapter.
     */
    @Override
    public int getItemCount() {
        return availableAllergies.size();
    }

    /**
     * ViewHolder class for the AvailableAllergiesAdapter.
     * This class holds the views for each item in the RecyclerView.
     */
    public class ViewHolder extends RecyclerView.ViewHolder {
        private TextView allergenName; // TextView to display the allergen name

        /**
         * Constructs a new ViewHolder.
         *
         * @param itemView The view for the item in the RecyclerView.
         */
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            allergenName = itemView.findViewById(R.id.tv_allergen_name);
        }

        /**
         * Binds the allergen data to the ViewHolder's views.
         *
         * @param allergen The name of the allergen to bind.
         */
        public void bind(String allergen) {
            allergenName.setText(allergen);
            itemView.setOnClickListener(v -> listener.onAddAllergen(allergen));
        }
    }
}
