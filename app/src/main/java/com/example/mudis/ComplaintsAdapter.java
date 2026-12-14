package com.example.mudis;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;

/**
 * Adapter for displaying a list of complaints in a RecyclerView.
 * This adapter handles the creation of view holders, binding data to views,
 * and managing interactions such as displaying complaint details and sending answers.
 */
public class ComplaintsAdapter extends RecyclerView.Adapter<ComplaintsAdapter.ViewHolder> {

    private final ArrayList<Complaint> complaints;
    private final Context context;

    public ComplaintsAdapter(ArrayList<Complaint> complaints, Context context) {
        this.complaints = complaints;
        this.context = context;
    }

    /**
     * Called when RecyclerView needs a new {@link ViewHolder} of the given type to represent
     * an item.
     * <p>
     * This new ViewHolder should be constructed with a new View that can represent the items
     * of the given type. You can either create a new View manually or inflate it from an XML
     * layout file.
     * <p>
     * The new ViewHolder will be used to display items of the adapter using
     * {@link #onBindViewHolder(ViewHolder, int)}. Since it will be re-used to display
     * different items in the data set, it is a good idea to cache references to sub views of
     * the View to avoid unnecessary {@link View#findViewById(int)} calls.
     *
     * @param parent   The ViewGroup into which the new View will be added after it is bound to
     *                 an adapter position.
     * @param viewType The view type of the new View.
     * @return A new ViewHolder that holds a View of the given view type.
     * @see #getItemViewType(int)
     * @see #onBindViewHolder(ViewHolder, int)
     */
    @NonNull
    @Override
    public ComplaintsAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_complaint, parent, false);
        return new ViewHolder(view);
    }

    /**
     * Called by RecyclerView to display the data at the specified position.
     * This method updates the contents of the ViewHolder to reflect the item at the
     * given position.
     *
     * @param holder The ViewHolder which should be updated to represent the contents of the
     *               item at the given position in the data set.
     * @param position The position of the item within the adapter's data set.
     */
    @Override
    public void onBindViewHolder(@NonNull ComplaintsAdapter.ViewHolder holder, int position) {
        Complaint complaint = complaints.get(position);
        holder.tvTitle.setText(complaint.getTitle());
        holder.tvType.setText(complaint.getType());
        holder.tvStatus.setText(complaint.getAnswer() == null || "No answer yet...".equals(complaint.getAnswer()) ? "No answer" : "Answered");
        holder.tvStatus.setTextColor(complaint.getAnswer() == null || "No answer yet...".equals(complaint.getAnswer()) ? Color.RED : Color.GREEN);

        holder.itemView.setOnClickListener(v -> showComplaintDialog(complaint));
    }

    /**
     * Displays a dialog showing the details of a complaint and allows the admin to provide an answer.
     *
     * The dialog includes:
     * - The title of the complaint.
     * - The text of the complaint.
     * - The current answer (or "No answer yet" if none).
     * - An image associated with the complaint, if available.
     * - An EditText field for the admin to write an answer.
     * - A "Send" button to submit the answer to Firestore.
     * - A "Close" button to dismiss the dialog.
     *
     * When the "Send" button is clicked and the answer field is not empty:
     * - The answer is saved to the "complaints" collection in Firestore, updating the document
     *   with the corresponding `complaint.getComplaintId()`.
     * - A success or failure Toast message is displayed.
     * - If successful, the local `complaint` object is updated with the new answer,
     *   and `notifyDataSetChanged()` is called to refresh the UI.
     *
     * The "Send" and "Close" button text colors are set to red.
     *
     * @param complaint The {@link Complaint} object containing the details of the complaint to display.
     */
    private void showComplaintDialog(Complaint complaint) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(complaint.getTitle());

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 10);

        TextView text = new TextView(context);
        text.setText("Complaint:\n" + complaint.getText() + "\n\nAnswer:\n" + (complaint.getAnswer() == null ? "No answer yet" : complaint.getAnswer()));
        layout.addView(text);

        if (complaint.getPhotoUrl() != null && !complaint.getPhotoUrl().isEmpty()) {
            ImageView image = new ImageView(context);
            Glide.with(context).load(complaint.getPhotoUrl()).into(image);
            layout.addView(image);
        }

        EditText input = new EditText(context);
        input.setHint("Write an answer");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        layout.addView(input);

        builder.setView(layout);

        builder.setPositiveButton("Send", (dialog, which) -> {
            String answer = input.getText().toString().trim();
            if (!answer.isEmpty()) {
                FirebaseFirestore.getInstance()
                        .collection("complaints")
                        .document(complaint.getComplaintId())
                        .update("answer", answer)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(context, "Answer sent", Toast.LENGTH_SHORT).show();
                            complaint.setAnswer(answer);
                            notifyDataSetChanged();
                        })
                        .addOnFailureListener(e -> Toast.makeText(context, "Failed to send", Toast.LENGTH_SHORT).show());
            }
        });

        builder.setNegativeButton("Close", (dialog, which) -> dialog.dismiss());
        AlertDialog dialog = builder.create();
        dialog.show();
        Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

        int redColor = ContextCompat.getColor(context, R.color.red); // или Color.RED, если без ресурса
        if (positive != null) positive.setTextColor(redColor);
        if (negative != null) negative.setTextColor(redColor);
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
     * ViewHolder class for displaying individual complaint items in a RecyclerView.
     * This class holds references to the UI elements within each item's layout.
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvType, tvStatus;

        /**
         * Constructs a new ViewHolder instance.
         *
         * This constructor initializes the ViewHolder with the provided item view.
         * It finds and stores references to the TextViews within the item view
         * that will be used to display the complaint's title, type, and status.
         *
         * @param itemView The View that represents a single item in the RecyclerView.
         *                 It must not be null.
         */
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvComplaintTitle);
            tvType = itemView.findViewById(R.id.tvComplaintType);
            tvStatus = itemView.findViewById(R.id.tvComplaintStatus);
        }
    }
}