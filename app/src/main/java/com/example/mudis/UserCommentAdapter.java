package com.example.mudis;

import static android.content.Context.MODE_PRIVATE;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

/**
 * Adapter for displaying user comments in a RecyclerView.
 * This adapter fetches and displays comments along with user information (username, avatar)
 * and handles user interactions like liking comments and navigating to the associated dish.
 */
public class UserCommentAdapter extends RecyclerView.Adapter<UserCommentAdapter.UserCommentViewHolder> {

    private ArrayList<Comment> comments; // List of comments to display
    private Context context; // Context of the adapter
    private FirebaseUser currentUser; // Current user

    /**
     * Constructs a new UserCommentAdapter.
     *
     * @param comments The list of comments to display.
     * @param context  The context of the adapter.
     */
    public UserCommentAdapter(ArrayList<Comment> comments, Context context) {
        this.comments = comments;
        this.context = context;
        this.currentUser = FirebaseAuth.getInstance().getCurrentUser();
    }

    /**
     * Creates a new {@link UserCommentViewHolder} by inflating the comment item layout.
     *
     * @param parent   The parent ViewGroup.
     * @param viewType The type of the view.
     * @return A new {@link UserCommentViewHolder} instance.
     */
    @NonNull
    @Override
    public UserCommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view;
        view = LayoutInflater.from(parent.getContext()).inflate(R.layout.comment_item, parent, false);
        return new UserCommentViewHolder(view, viewType);
    }

    /**
     * Binds comment data to the {@link UserCommentViewHolder} at the specified position.
     * Fetches user information, displays comment details, handles like functionality,
     * and sets an OnClickListener to navigate to the associated dish.
     *
     * @param holder   The ViewHolder to bind data to.
     * @param position The position of the item in the data set.
     */
    @Override
    public void onBindViewHolder(@NonNull UserCommentAdapter.UserCommentViewHolder holder, int position) {
        Comment comment = comments.get(position);
        // Fetch user data from the database
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference userRef = db.collection("users").document(comment.getUserId());

        userRef.get().addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
            @Override
            public void onSuccess(DocumentSnapshot documentSnapshot) {
                if (documentSnapshot.exists()) {
                    String username = documentSnapshot.getString("nickname");
                    String avatarUrl = documentSnapshot.getString("profileImageUrl");

                    holder.tvUsername.setText(username);
                    Glide.with(context).load(avatarUrl).placeholder(R.drawable.profile_placeholder).error(R.drawable.profile_placeholder).circleCrop().into(holder.ivAvatar);
                }
            }
        });

        holder.tvCommentText.setText(comment.getCommentText()); // Set comment text
        holder.tvTimestamp.setText(comment.getCommentDate()); // Set comment timestamp
        holder.tvLikeCount.setText(String.valueOf(comment.getLikeCount())); // Set like count

        // Toggle like functionality
        if(currentUser != null) {
            boolean isLiked = false;
            if (comment.getUserLikes() != null) {
                // Check if the current user has liked the comment
                isLiked = comment.getUserLikes().getOrDefault(currentUser.getUid(), false);
            } else {
                comment.setUserLikes(new HashMap<>());  // Initialize if null
            }
            // Set the heart icon based on the like status
            holder.ivHeart.setImageResource(isLiked ? R.drawable.ic_heart_clicked : R.drawable.ic_heart);
        }
        else {
            Toast.makeText(context, "You have to be logged in to like!", Toast.LENGTH_SHORT).show();
        }

        // Handle like button click
        holder.itemView.setOnClickListener(v -> {
            // Save scanned dish to SP
            SharedPreferences preferences = context.getSharedPreferences("AppPreferences", MODE_PRIVATE);
            SharedPreferences.Editor editor = preferences.edit();
            editor.putString("lastScannedId", comment.getDishId());
            editor.apply();

            // Open dish page through home activity
            Intent intent = new Intent(context, HomeActivity.class);
            intent.putExtra("openDishPage", true);
            context.startActivity(intent);
        });
    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     *
     * @return The total number of items in this adapter.
     */
    @Override
    public int getItemCount() {
        return comments.size();
    }

    /**
     * ViewHolder for displaying individual user comments in a RecyclerView.
     * Holds references to the views within a single comment item layout.
     */
    public class UserCommentViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsername, tvCommentText, tvLikeCount, tvTimestamp; // Views for displaying comment details
        ImageView ivAvatar; // View for displaying user avatar
        ImageView ivHeart; // View for displaying heart icon

        /**
         * Constructs a new UserCommentViewHolder.
         *
         * @param itemView The view representing the comment item.
         * @param viewType The type of the view (not used in this implementation).
         */
        public UserCommentViewHolder(@NonNull View itemView, int viewType) {
            super(itemView);
            // Initialize views
            tvUsername = itemView.findViewById(R.id.tvUsername);
            tvCommentText = itemView.findViewById(R.id.tvCommentText);
            tvLikeCount = itemView.findViewById(R.id.tvLikeCount);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            ivHeart = itemView.findViewById(R.id.ivHeart);
        }
    }
}