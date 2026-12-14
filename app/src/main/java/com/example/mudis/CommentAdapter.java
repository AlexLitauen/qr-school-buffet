package com.example.mudis;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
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
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for displaying comments. It handles two view types:
 * one for adding a new comment and one for displaying existing comments.
 * It also includes functionality for liking comments.
 */
public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {

    private ArrayList<Comment> comments; // List of comments
    private Context context; // Context of the adapter
    private FirebaseUser currentUser; // Currently logged-in user
    private String dishId; // ID of the dish associated with the comments
    private static final int VIEW_TYPE_NEW_COMMENT = 0; // View type for adding a new comment
    private static final int VIEW_TYPE_COMMENT = 1; // View type for displaying existing comments

    /**
     * Constructs a new CommentAdapter.
     *
     * @param comments The list of comments to display (excluding the new comment input field).
     * @param context The context from which the adapter is created.
     * @param dishId The ID of the dish associated with these comments.
     */
    public CommentAdapter(ArrayList<Comment> comments, Context context, String dishId) {
        this.comments = comments;
        this.context = context;
        this.currentUser = FirebaseAuth.getInstance().getCurrentUser();
        this.dishId = dishId;
    }

    /**
     * Creates new ViewHolder objects for the RecyclerView. This method is called
     * by the RecyclerView when it needs a new ViewHolder to represent an item.
     * It inflates the appropriate layout based on the view type (new comment input
     * or existing comment display).
     *
     * @param parent The ViewGroup into which the new View will be added after it is bound to
     *               an adapter position.
     * @param viewType The type of the new View. This corresponds to the values returned by
     *                 {@link #getItemViewType(int)}.
     * @return A new CommentViewHolder that holds a View of the given view type.
     */
    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view;
        if (viewType == VIEW_TYPE_NEW_COMMENT) {
            view = LayoutInflater.from(parent.getContext()).inflate(R.layout.new_comment_item, parent, false);
        } else {
            view = LayoutInflater.from(parent.getContext()).inflate(R.layout.comment_item, parent, false);
        }
        return new CommentViewHolder(view, viewType);
    }

    /**
     * Called by RecyclerView to display the data at the specified position. This method updates the
     * contents of the {@link CommentViewHolder#itemView} to reflect the item at the given position.
     * This method also handles the logic for both the "new comment" input item and the standard
     * comment items, including fetching user data and handling click listeners for submitting
     * new comments and toggling likes on existing comments.
     *
     * @param holder The ViewHolder which should be updated to represent the contents of the
     *               item at the given position in the data set.
     * @param position The position of the item within the adapter's data set.
     */
    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, @SuppressLint("RecyclerView") int position) {
        if (getItemViewType(position) == VIEW_TYPE_NEW_COMMENT) {
            if(currentUser != null) {
                String uid = currentUser.getUid();
                DocumentReference userRef = FirebaseFirestore.getInstance().collection("users").document(uid);
                userRef.get().addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                                                       @Override
                                                       public void onSuccess(DocumentSnapshot documentSnapshot) {
                                                           if (documentSnapshot.exists()) {
                                                               String profileImageUrl = documentSnapshot.getString("profileImageUrl");
                                                               // Load the profile image using Glide
                                                               Glide.with(context).load(profileImageUrl).placeholder(R.drawable.profile_placeholder).error(R.drawable.profile_placeholder).circleCrop().into(holder.ivAvatar);
                                                           }
                                                       }
                                                   });
                holder.btSubmitComment.setOnClickListener(v -> {
                    String commentText = holder.etNewComment.getText().toString().trim();
                    if (!commentText.isEmpty()) {
                        submitNewComment(commentText);
                        holder.etNewComment.setText(""); // Clear the input field after submitting
                    } else {
                        Toast.makeText(context, "Comment cannot be empty", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            else{
                holder.btSubmitComment.setOnClickListener(v -> {
                    Toast.makeText(context, "You have to be logged in to write comments!", Toast.LENGTH_SHORT).show();
                });
            }
        } else { // Handle standard comment items
            // Note: position - 1 is used because the first item (position 0) is the new comment input field
            Comment comment = comments.get(position - 1);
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
                    isLiked = comment.getUserLikes().getOrDefault(currentUser.getUid(), false);
                } else {
                    comment.setUserLikes(new HashMap<>());  // Initialize if null
                }
                holder.ivHeart.setImageResource(isLiked ? R.drawable.ic_heart_clicked : R.drawable.ic_heart); // Set heart icon

                holder.ivHeart.setOnClickListener(v -> toggleLike(comment, holder)); // Handle like click
            }
            else {
                holder.ivHeart.setOnClickListener(v -> Toast.makeText(context,
                                "You have to be logged in to like!",
                                Toast.LENGTH_SHORT).show());
            }
        }
    }

    /**
     * Toggles the like status of a comment for the current user.
     * It updates the like count and the list of users who liked the comment in Firebase Firestore
     * and updates the UI of the specific comment item.
     *
     * @param comment The {@link Comment} object to toggle the like status for.
     * @param holder  The {@link CommentViewHolder} corresponding to the comment item to update its UI.
     */
    private void toggleLike(Comment comment, CommentViewHolder holder) {
        boolean isLiked = comment.getUserLikes().getOrDefault(currentUser.getUid(), false); // Get current like status
        FirebaseFirestore db = FirebaseFirestore.getInstance(); // Get Firestore instance
        DocumentReference commentRef = db.collection("comments").document(comment.getId()); // Get comment reference

        if (isLiked) {
            // Remove like
            commentRef.update("userLikes." + currentUser.getUid(), FieldValue.delete());
            comment.setLikeCount(comment.getLikeCount() - 1);
            commentRef.update("likeCount", FieldValue.increment(-1));
        } else {
            // Add like
            commentRef.update("userLikes." + currentUser.getUid(), true);
            comment.setLikeCount(comment.getLikeCount() + 1);
            commentRef.update("likeCount", FieldValue.increment(1));
        }

        // Update UI
        comment.getUserLikes().put(currentUser.getUid(), !isLiked); // Update like status
        holder.tvLikeCount.setText(String.valueOf(comment.getLikeCount())); // Update like count
        holder.ivHeart.setImageResource(!isLiked ? R.drawable.ic_heart_clicked : R.drawable.ic_heart); // Update heart icon
    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     * This includes the one item for adding a new comment and the number of existing comments.
     *
     * @return The total number of items in this adapter.
     */
    @Override
    public int getItemCount() {
        return 1 + comments.size();
    }

    /**
     * ViewHolder class for the CommentAdapter. This class holds the references
     * to the views within each item of the RecyclerView. It is designed to handle
     * two different view types: one for the "new comment" input field and one
     * for displaying individual comments.
     */
    public class CommentViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsername, tvCommentText, tvLikeCount, tvTimestamp; // Text views for comment details
        ImageView ivAvatar; // Image view for user avatar
        ImageView ivHeart; // Image view for heart icon
        EditText etNewComment; // Edit text for new comment input
        ImageButton btSubmitComment; // Button to submit new comment

        /**
         * Constructs a new CommentViewHolder.
         *
         * @param itemView The view for the comment item.
         * @param viewType The type of the view (either {@link #VIEW_TYPE_NEW_COMMENT} or {@link #VIEW_TYPE_COMMENT}).
         *                 This is used to determine which views to initialize.
         */
        public CommentViewHolder(@NonNull View itemView, int viewType) {
            super(itemView);
            if (viewType == VIEW_TYPE_NEW_COMMENT) {
                ivAvatar = itemView.findViewById(R.id.ivAvatar);
                etNewComment = itemView.findViewById(R.id.etNewComment);
                btSubmitComment = itemView.findViewById(R.id.btSubmitComment);
            } else {
                tvUsername = itemView.findViewById(R.id.tvUsername);
                tvCommentText = itemView.findViewById(R.id.tvCommentText);
                tvLikeCount = itemView.findViewById(R.id.tvLikeCount);
                tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
                ivAvatar = itemView.findViewById(R.id.ivAvatar);
                ivHeart = itemView.findViewById(R.id.ivHeart);
            }
        }
    }

    /**
     * Submits a new comment to the Firestore database.
     * Creates a new {@link Comment} object with the provided text, user details,
     * current date, initializes like count to 0, and associates it with the current dish.
     * Upon successful addition to Firestore, it updates the local comment list,
     * sets the Firestore-generated ID for the new comment, and notifies the adapter
     * to refresh the UI. Handles failure by showing a Toast message.
     *
     * @param commentText The text content of the new comment.
     */
    private void submitNewComment(String commentText) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Create a new Comment object with user details and an empty likes map
        Comment newComment = new Comment(); // Create a new Comment object
        newComment.setUserId(currentUser.getUid()); // Set user ID
        newComment.setCommentText(commentText); // Set comment text
        newComment.setCommentDate(new SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH).format(new Date())); // Set comment date
        newComment.setLikeCount(0); // Initialize like count
        newComment.setDishId(dishId); // Set dish ID
        newComment.setUserLikes(new HashMap<>()); // Initialize with an empty likes map

        // Add the new comment to Firestore
        db.collection("comments")
                .add(newComment)
                .addOnSuccessListener(documentReference -> {
                    newComment.setId(documentReference.getId()); // Set Firestore ID to the comment
                    comments.add(0, newComment); // Add new comment at the top after the input field
                    notifyDataSetChanged(); // Refresh the RecyclerView
                })
                .addOnFailureListener(e -> {
                    // Handle failure (e.g., show an error message)
                    Toast.makeText(context, "Failed to post comment. Please try again.", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Returns the view type for the item at the given position.
     * The first item (position 0) is always treated as the new comment input view type,
     * while all subsequent items are treated as standard comment view types.
     *
     * @param position The position of the item within the adapter's data set.
     * @return The view type of the item at the specified position.
     * @see #VIEW_TYPE_NEW_COMMENT
     * @see #VIEW_TYPE_COMMENT
     */
    @Override
    public int getItemViewType(int position) {
        return (position == 0) ? VIEW_TYPE_NEW_COMMENT : VIEW_TYPE_COMMENT;
    }
}