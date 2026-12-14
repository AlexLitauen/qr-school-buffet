package com.example.mudis;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;

/**
 * Adapter class for displaying a list of menu items in a RecyclerView.
 * This adapter handles the creation of view holders, binding data to views,
 * and managing interactions such as deleting, editing, and generating QR codes for dishes.
 */
public class WorkerMenuAdapter extends RecyclerView.Adapter<WorkerMenuAdapter.MenuViewHolder> {

    private WorkerMenuFragment parentFragment;
    private final ArrayList<Dish> menuItems;
    private Context context;

    /**
     * Constructor for the WorkerMenuAdapter.
     *
     * @param menuItems An ArrayList of Dish objects representing the items to be displayed in the menu.
     * @param context   The Context in which the adapter is operating, typically the calling Activity or Fragment.
     */
    public WorkerMenuAdapter(WorkerMenuFragment fragment, ArrayList<Dish> menuItems, Context context) {
        this.parentFragment = fragment;
        this.context = context;
        this.menuItems = menuItems;
    }

    /**
     * Called when RecyclerView needs a new {@link MenuViewHolder} of the given type to represent
     * an item.
     * <p>
     * This new ViewHolder should be constructed with a new View that can represent the items
     * of the given type. You can either create a new View manually or inflate it from an XML
     * layout file.
     * <p>
     * The new ViewHolder will be used to display items of the adapter using
     * {@link #onBindViewHolder(MenuViewHolder, int)}. Since it will be re-used to display
     * different items in the data set, it is a good idea to cache references to sub views of
     * the View to avoid unnecessary {@link View#findViewById(int)} calls.
     *
     * @param parent   The ViewGroup into which the new View will be added after it is bound to
     *                 an adapter position.
     * @param viewType The view type of the new View. This is usually the same as the item type.
     * @return A new MenuViewHolder that holds a View of the given view type.
     */
    @NonNull
    @Override
    public MenuViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_worker_menu, parent, false);
        return new MenuViewHolder(view);
    }

    /**
     * Called by RecyclerView to display the data at the specified position.
     * This method updates the contents of the ViewHolder's itemView to reflect the
     * item at the given position.
     *
     * @param holder   The ViewHolder to be updated.
     * @param position The position of the item in the data set.
     */
    @Override
    public void onBindViewHolder(@NonNull MenuViewHolder holder, @SuppressLint("RecyclerView") int position) {
        Dish dish = menuItems.get(holder.getAbsoluteAdapterPosition());
        holder.tvDishName.setText(dish.getName());
        holder.tvDishDescription.setText(dish.getDescription());
        Glide.with(context).load(dish.getImageUrl()).placeholder(R.drawable.dish_placeholder).error(R.drawable.dish_placeholder).into(holder.ivDishImage);
        holder.icondelete.setOnClickListener(v -> {
                AlertDialog.Builder builder = new AlertDialog.Builder(context);
                builder.setTitle("Delete Dish");
                builder.setMessage("Are you sure you want to delete this dish?");

                builder.setPositiveButton("Yes", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // Call the method to delete the dish from Firestore
                        deleteDishFromFirestore(dish.getDishId());
                    }
                });

                builder.setNegativeButton("No", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // Simply dismiss the dialog
                        dialog.dismiss();
                    }
                });

                AlertDialog dialog = builder.create();
                dialog.show();

                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(v.getContext(), R.color.red));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(v.getContext(), R.color.red));
            });
        holder.iconedit.setOnClickListener(v -> {
            AddDishDialog dialog = new AddDishDialog();
            dialog.setDishToEdit(menuItems.get(position));
            dialog.setParentFragment(parentFragment); // Custom method to set the parent
            dialog.show(parentFragment.getChildFragmentManager(), "AddDishDialog");
        });
        holder.itemView.setOnClickListener(v -> {
            Bitmap qrCodeBitmap = generateQRCode(dish.getDishId());

            if (qrCodeBitmap != null) {
                LayoutInflater inflater = LayoutInflater.from(context);
                View dialogView = inflater.inflate(R.layout.popup_dish_info, null);

                TextView tvDishTitle = dialogView.findViewById(R.id.tvDishTitle);
                tvDishTitle.setText("Dish: " + dish.getName());

                ImageView qrImageView = dialogView.findViewById(R.id.qrCodeImage);
                qrImageView.setImageBitmap(qrCodeBitmap);

                AlertDialog.Builder builder = new AlertDialog.Builder(context);
                builder.setView(dialogView);

                AlertDialog dialog = builder.create();
                dialog.show();

                Button setDishBtn = dialogView.findViewById(R.id.setAsDishOfDayBtn);
                Button saveBtn = dialogView.findViewById(R.id.saveQrBtn);
                ImageView closeBtn = dialogView.findViewById(R.id.btClose);

                setDishBtn.setOnClickListener(v1 -> {
                    setAsDishOfTheDay(dish.getDishId());
                    Toast.makeText(context, "Set as Dish of the Day", Toast.LENGTH_SHORT).show();
                });

                saveBtn.setOnClickListener(v2 -> {
                    saveQrBitmapToStorage(qrCodeBitmap);
                });

                closeBtn.setOnClickListener(v3 -> dialog.dismiss());

            } else {
                Toast.makeText(context, "Failed to generate QR code", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setAsDishOfTheDay(String dishId) {
        if (dishId != null) {
            FirebaseDatabase.getInstance()
                    .getReference("dishOfTheDay")
                    .setValue(dishId);
        }
    }

    private void saveQrBitmapToStorage(Bitmap bitmap) {
        String fileName = "qr_code_" + System.currentTimeMillis() + ".png";
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/QR_Codes");

        Uri uri = context.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            Toast.makeText(context, "QR saved to gallery", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(context, "Failed to save QR", Toast.LENGTH_SHORT).show();
        }
    }


    /**
     * Deletes a dish from the Firestore database.
     *
     * This method takes a dish ID as input and attempts to delete the corresponding
     * document from the "dishes" collection in Firestore.
     *
     * Upon successful deletion:
     * - A success Toast message is displayed to the user.
     * - The data in the associated `MenuActivity` is re-initialized (likely to refresh the UI).
     *
     * Upon failure:
     * - A failure Toast message is displayed to the user, including the error message.
     *
     * @param dishId The unique identifier (document ID) of the dish to be deleted.
     */ // This method deletes a dish from Firestore
        private void deleteDishFromFirestore(String dishId) {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("dishes")
                    .document(dishId)
                    .delete()
                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                        @Override
                        public void onSuccess(Void aVoid) {
                            // Successfully deleted
                            Toast.makeText(context, "Dish deleted successfully", Toast.LENGTH_SHORT).show();
                            //((MenuActivity) context).initializeData();
                            parentFragment.initializeData();
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            // Deletion failed
                            Toast.makeText(context, "Failed to delete dish: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        }

    /**
     * Returns the total number of items in the data set held by the adapter.
     *
     * @return The total number of items in this adapter.
     */
    @Override
    public int getItemCount() {
        return menuItems.size();
    }

    /**
     * ViewHolder class for menu items in a RecyclerView.
     * This class holds references to the views for each menu item,
     * allowing for efficient recycling of views as the user scrolls.
     */
    static class MenuViewHolder extends RecyclerView.ViewHolder {

        TextView tvDishName;
        TextView tvDishDescription;
        ImageView ivDishImage;
        ImageView iconedit;
        ImageView icondelete;

        /**
         * Constructor for the MenuViewHolder.
         *
         * Initializes the views within the item layout.
         *
         * @param itemView The view of the individual menu item.
         */
        public MenuViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDishName = itemView.findViewById(R.id.tvDishName);
            tvDishDescription = itemView.findViewById(R.id.tvDishDescription);
            ivDishImage = itemView.findViewById(R.id.ivDishImage);
            icondelete = itemView.findViewById(R.id.icondelete);
            iconedit = itemView.findViewById(R.id.iconedit);
        }
    }
    /**
     * Generates a QR code bitmap from the given text.
     *
     * @param text The text to encode into the QR code.
     * @return A Bitmap representing the QR code, or null if an error occurs during generation.
     */
    private Bitmap generateQRCode(String text) {
        try {
            MultiFormatWriter writer = new MultiFormatWriter();
            BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, 400, 400);
            BarcodeEncoder encoder = new BarcodeEncoder();
            return encoder.createBitmap(bitMatrix);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
