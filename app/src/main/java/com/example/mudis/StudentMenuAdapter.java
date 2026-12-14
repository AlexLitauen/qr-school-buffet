package com.example.mudis;

import static androidx.core.content.ContentProviderCompat.requireContext;
import static androidx.core.util.Preconditions.checkArgument;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class StudentMenuAdapter extends RecyclerView.Adapter<StudentMenuAdapter.MenuViewHolder> {

    private StudentMenuFragment parentFragment;
    private final ArrayList<Dish> menuItems;
    private Context context;

    public StudentMenuAdapter(StudentMenuFragment fragment, ArrayList<Dish> menuItems, Context context) {
        this.parentFragment = fragment;
        this.context = context;
        this.menuItems = menuItems;
    }

    @NonNull
    @Override
    public MenuViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_menu, parent, false);
        return new MenuViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MenuViewHolder holder, @SuppressLint("RecyclerView") int position) {
        Dish dish = menuItems.get(holder.getAbsoluteAdapterPosition());

        holder.tvDishName.setText(dish.getName());
        holder.tvDishDescription.setText(dish.getDescription());

        Glide.with(context)
                .load(dish.getImageUrl())
                .placeholder(R.drawable.dish_placeholder)
                .error(R.drawable.dish_placeholder)
                .into(holder.ivDishImage);

        holder.btAddToCart.setOnClickListener(v -> {
            addToCart(dish.getDishId());
        });

        holder.itemView.setOnClickListener(v -> {
            // Save scanned dish to SharedPreferences
            SharedPreferences preferences = parentFragment.requireContext().getSharedPreferences("AppPreferences", Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = preferences.edit();
            editor.putString("lastScannedId", dish.getDishId());
            editor.apply();
            loadFragment(new DishPageFragment(), "Dish of the day");
        });
    }

    private void loadFragment(Fragment fragment, String title){
        // Open QR scanner
        FragmentTransaction transaction = parentFragment.getParentFragmentManager().beginTransaction();

        // Add custom animations
        transaction.setCustomAnimations(
                R.anim.enter_from_right,  // Enter animation for the new fragment
                R.anim.exit_to_left,      // Exit animation for the current fragment
                R.anim.enter_from_left,   // Enter animation for the current fragment when returning
                R.anim.exit_to_right      // Exit animation for the new fragment when returning
        );

        transaction.replace(R.id.fragment_container, fragment);
        transaction.addToBackStack(null);

        transaction.commitAllowingStateLoss();
        // Set the toolbar title to the fragment's title
        Objects.requireNonNull(((AppCompatActivity) parentFragment.requireActivity()).getSupportActionBar()).setTitle(title);
    }

    private void addToCart(String dishId) {
        SharedPrefCartHelper.addDishToCart(context, dishId);
    }

    @Override
    public int getItemCount() {
        return menuItems.size();
    }

    static class MenuViewHolder extends RecyclerView.ViewHolder {
        TextView tvDishName;
        TextView tvDishDescription;
        ImageView ivDishImage;
        Button btAddToCart;

        public MenuViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDishName = itemView.findViewById(R.id.tvDishName);
            tvDishDescription = itemView.findViewById(R.id.tvDishDescription);
            ivDishImage = itemView.findViewById(R.id.ivDishImage);
            btAddToCart = itemView.findViewById(R.id.btAddToCart);
        }
    }
}
