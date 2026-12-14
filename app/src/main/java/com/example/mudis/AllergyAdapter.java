package com.example.mudis;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * An adapter for displaying a list of allergens associated with a dish, highlighting those to which
 * the user is allergic.
 * This adapter is designed to be used with a RecyclerView.
 */
public class AllergyAdapter extends RecyclerView.Adapter<AllergyAdapter.AllergyViewHolder> {

    private ArrayList<String> userAllergies; // User's allergies
    private ArrayList<String> dishAllergens; // Dish's allergens

    /**
     * Constructs a new AllergyAdapter.
     *
     * @param userAllergies An ArrayList of Strings representing the user's known allergies.
     * @param dishAllergens An ArrayList of Strings representing the allergens present in the dish.
     */
    public AllergyAdapter(ArrayList<String> userAllergies, ArrayList<String> dishAllergens) {
        this.userAllergies = userAllergies;
        this.dishAllergens = dishAllergens;
    }

    /**
     * Called when RecyclerView needs a new {@link AllergyViewHolder} of the given type to represent
     * an item.
     *
     * @param parent The ViewGroup into which the new View will be added after it is bound to
     *               an adapter position.
     * @param viewType The view type of the new View.
     *
     * @return A new ViewHolder that holds a View of the given view type.
     */
    @NonNull
    @Override
    public AllergyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.allergy_item, parent, false);
        return new AllergyViewHolder(view);
    }

    /**
     * Called by RecyclerView to display the data at the specified position.
     * This method updates the contents of the {@link AllergyViewHolder#itemView}
     * to reflect the allergen at the given position and highlights it if the user is allergic.
     *
     * @param holder The ViewHolder which should be updated to represent the contents of the item at the given position in the data set.
     * @param position The position of the item within the adapter's data set.
     */
    @Override
    public void onBindViewHolder(@NonNull AllergyViewHolder holder, int position) {
        String allergen = dishAllergens.get(position);
        holder.tvAllergyName.setText(allergen);

        // Highlight if the user is allergic
        if (userAllergies.contains(allergen)) {
            holder.tvAllergyName.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.red));
            holder.ivIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.red));
        }
    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     *
     * @return The total number of items in this adapter.
     */
    @Override
    public int getItemCount() {
        return dishAllergens.size();
    }

    /**
     * ViewHolder class to hold the views for each allergy item in the RecyclerView.
     */
    static class AllergyViewHolder extends RecyclerView.ViewHolder {
        TextView tvAllergyName; // TextView to display the allergy name
        ImageView ivIcon; // ImageView to display an icon

        /**
         * Constructs a new AllergyViewHolder.
         *
         * @param itemView The view that you inflated in {@link #onCreateViewHolder(ViewGroup, int)}.
         *                 This view is assumed to contain a TextView with ID `R.id.tvAllergyName`
         *                 for displaying the allergy name and an ImageView with ID `R.id.ivAllergyIcon`
         *                 for displaying an icon.
         */
        public AllergyViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAllergyName = itemView.findViewById(R.id.tvAllergyName);
            ivIcon = itemView.findViewById(R.id.ivAllergyIcon);
        }
    }
}