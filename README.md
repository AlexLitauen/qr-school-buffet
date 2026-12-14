# Mana Briya — Students (`מנ"א בריא - תלמידים`)

An Android application built to digitize the school cafeteria experience, providing students with instant QR-based access to dish details, automated allergen warnings, community ratings, and direct feedback channels.

🏆 **1st Place Winner** — School Final Project Competition (Atid Yoana Jabotinsky High School, 2025).

> **Visual Documentation & APK:**  
> Full UI walkthroughs, annotated screenshots, UML class diagrams, database schemas, and test reports are available in the project book included in this repository: **[`טיק פרוייקט מנא בריא.pdf`](./טיק%20פרוייקט%20מנא%20בריא.pdf)**.  
> A pre-built installation package is also provided in **[`ManaBriya.apk`](./MudisFinal.apk)** *(Note: remote dish and complaint images hosted on Firebase Storage may no longer load due to Firebase Storage billing policy changes; all original UI states are documented in the PDF report).*

---

## Repository Branches

* **`contest-v1` (Default Branch):** The complete, award-winning competition release focused on student nutrition transparency, allergy protection, dish ratings/reviews, and anonymous or user-linked complaints.
* **`v2-orders`:** Post-competition iteration developed upon school request to transition the app into an operational **meal pre-ordering platform**, unifying student and cafeteria staff interfaces with dynamic role-based switching and AI-assisted menu creation.

---

## Core Features (`contest-v1`)

* **Continuous QR Dish Scanner:** Built on ZXing (`DecoratedBarcodeView`) with flashlight toggle, haptic feedback (`VibratorManager`), duplicate-scan prevention, and automatic user scan counter tracking.
* **Automated Allergen Detection & Alerts:** Students manage personal allergies from a curated list (e.g., Gluten, Dairy, Eggs, Nuts, Soy, Wheat, Sesame, Legumes) to prevent input typos. Scanning a dish containing any matching allergen triggers an immediate warning dialog and highlights the specific allergens on the dish page.
* **Dish Info & Social Feedback:** Displays dish photo, price (₪), description, ingredients, vegan indicator, weighted average rating, personal star rating, and comment threads sorted by like count.
* **Complaint & Resolution System:** Allows submitting general or dish-specific complaints (with optional photo upload from camera/gallery) either anonymously or via a registered account, with staff responses viewable in the user's profile.
* **Dynamic User Profile & Navigation:** Supports Firebase email/password authentication, persistent session state via `SharedPreferences`, a dynamic `NavigationDrawer` adapting to authenticated vs. guest modes, personal activity statistics, and history tabs (`My Commentaries`, `My Complaints`).
* **Dish of the Day:** Featured directly on the Home screen and synchronized in real time.

---

## Tech Stack & Architecture

* **Language & Platform:** Java, Android SDK (API 35), Material Components, XML Layouts
* **Architecture:** Single-Activity / Multi-Fragment navigation (`HomeActivity` managing `HomeFragment`, `CustomCaptureFragment`, `DishPageFragment`, `UserProfileFragment`, `MyCommentariesFragment`, `MyComplaintsFragment`, and `ComplaintFragment`), alongside dedicated `LoginActivity` and `SignUpActivity`, cleanly separated from POJO data models (`Dish`, `Comment`, `Complaint`, `UserModel`) and custom `RecyclerView` adapters.
* **Backend & Cloud (Firebase):**
  * **Firebase Authentication:** User registration, login, and session management.
  * **Cloud Firestore:** Collections for `users`, `dishes`, `comments`, and `complaints`, utilizing embedded maps for per-user ratings and comment likes.
  * **Firebase Realtime Database:** Low-latency synchronization for `dishOfTheDay`.
  * **Firebase Storage:** Cloud storage for dish images, user avatars, and complaint photo attachments.
* **Key Libraries:** `zxing-android-embedded` (QR scanning), `Glide` (image loading & caching), Google `FlexboxLayout` (allergy tag chips).

---

## Project Evolution: `v2-orders` Iteration

Following the 1st-place win at the school competition, the project was commissioned for real-world deployment in the school cafeteria, leading to the architecture in the `v2-orders` branch:

1. **Shift from Reviews to Pre-Orders:** Replaced the student comments and complaints modules with an end-to-end meal pre-ordering flow so students can order ahead between classes.
2. **Unified Student & Staff App:** Integrated the cafeteria staff management application (originally built in parallel by a project teammate) into a single codebase with **dynamic role switching** (`worker` flag in Firestore) rather than maintaining two separate apps.
3. **AI-Assisted Menu Descriptions:** Integrated the OpenAI API into the staff dish-creation workflow (`AddDishDialog`) to help cafeteria workers automatically generate clear dish descriptions.

---

## Setup & Local Build

1. Clone the repository:
   ```bash
   git clone [https://github.com/AlexLitauen/qr-school-buffet.git](https://github.com/AlexLitauen/qr-school-buffet.git)
2. Open the project in Android Studio.
3. Add your own google-services.json configuration file from the Firebase Console into the app/ directory (excluded from version control for security).
4. Sync Gradle and run on an Android device or emulator with camera access.
