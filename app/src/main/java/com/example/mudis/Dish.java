package com.example.mudis;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a dish with its properties, including ID, name, description, price,
 * allergens, rating information, image URL, and vegan status.
 * This class implements the {@link Parcelable} interface to allow for efficient
 * serialization and deserialization of Dish objects for inter-process communication
 * (e.g., passing data between Activities or Fragments).
 */
public class Dish implements Parcelable {
    private String dishId; // Unique identifier for the dish
    private String name; // Name of the dish
    private String description; // Description of the dish
    private double price; // Price of the dish
    private ArrayList<String> allergies; // List of allergens associated with the dish
    private float totalRating; // Total rating given to the dish
    private int ratingCount; // Number of ratings received for the dish
    private String imageUrl; // URL of the dish's image
    private boolean isVegan; // Flag indicating if the dish is vegan or not

    /**
     * Constructs a new Dish object.
     *
     * @param dishId      The unique identifier for the dish.
     * @param name        The name of the dish.
     * @param description A description of the dish.
     * @param price       The price of the dish.
     * @param allergies   A list of allergens present in the dish.
     * @param totalRating The sum of all ratings received for the dish.
     * @param ratingCount The number of ratings received for the dish.
     * @param imageUrl    The URL of an image of the dish.
     * @param isVegan     A boolean indicating whether the dish is vegan.
     */
    public Dish(String dishId, String name, String description, double price, ArrayList<String> allergies, float totalRating, int ratingCount, String imageUrl, boolean isVegan) {
        this.dishId = dishId;
        this.name = name;
        this.description = description;
        this.price = price;
        this.allergies = allergies;
        this.totalRating = totalRating;
        this.ratingCount = ratingCount;
        this.imageUrl = imageUrl;
        this.isVegan = isVegan;
    }

    // No-argument constructor (required for Firestore deserialization)
    public Dish() {
    }

    // Parcelable implementation
    protected Dish(Parcel in) {
        dishId = in.readString();
        name = in.readString();
        description = in.readString();
        price = in.readDouble();
        allergies = in.createStringArrayList();
        totalRating = in.readFloat();
        ratingCount = in.readInt();
        imageUrl = in.readString();
        isVegan = in.readByte() != 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(dishId);
        dest.writeString(name);
        dest.writeString(description);
        dest.writeDouble(price);
        dest.writeStringList(allergies);
        dest.writeFloat(totalRating);
        dest.writeInt(ratingCount);
        dest.writeString(imageUrl);
        dest.writeByte((byte) (isVegan ? 1 : 0));
    }

    /**
     * Describe the kinds of special objects contained in this Parcelable's
     * marshalled representation.
     *
     * @return A bitmask indicating the set of special object types marshalled
     * by this Parcelable object.
     */
    @Override
    public int describeContents() {
        return 0;
    }

    /**
     * The {@link Creator} for the {@link Dish} class, required for implementing the {@link Parcelable} interface.
     * This allows for the object to be parceled and unparceled, which is necessary for passing the object between
     * Android components like Activities or Services.
     */
    public static final Creator<Dish> CREATOR = new Creator<Dish>() {
        @Override
        public Dish createFromParcel(Parcel in) {
            return new Dish(in);
        }

        @Override
        public Dish[] newArray(int size) {
            return new Dish[size];
        }
    };

    // Getter and setter methods for the Dish properties
    public String getDishId() {
        return dishId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getPrice() {
        return price;
    }

    public ArrayList<String> getAllergies() {
        return allergies;
    }

    public float getTotalRating() { return totalRating; }

    public void setTotalRating(float totalRating) { this.totalRating = totalRating; }

    public int getRatingCount() { return ratingCount; }

    public void setRatingCount(int ratingCount) { this.ratingCount = ratingCount; }

    public String getImageUrl() {
        return imageUrl;
    }

    public float getAverageRating() {
        return ratingCount == 0 ? 0 : totalRating / ratingCount;
    }

    public boolean getIsVegan() { return isVegan; }

    public void setIsVegan(boolean isVegan) { this.isVegan = isVegan; }
}