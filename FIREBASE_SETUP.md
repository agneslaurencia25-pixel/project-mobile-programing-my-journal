# Firebase Setup Instructions

## Prerequisites
- Android Studio with the project opened
- Google account for Firebase console access

## Step 1: Create Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Click "Add project"
3. Enter project name (e.g., "My Journal")
4. Follow the setup wizard

## Step 2: Add Android App to Firebase

1. In Firebase Console, click the Android icon to add an Android app
2. Enter the package name: `com.example.myjournal`
3. (Optional) Enter app nickname: `My Journal`
4. Click "Register app"
5. Download `google-services.json`
6. Copy `google-services.json` to: `app/google-services.json`
7. Click "Next" and finish the setup

## Step 3: Enable Firebase Authentication

1. In Firebase Console, go to **Authentication** > **Sign-in method**
2. Enable **Email/Password** sign-in provider
3. Click "Save"

## Step 4: Enable Cloud Firestore

1. In Firebase Console, go to **Firestore Database**
2. Click "Create database"
3. Choose a location (recommended: Select a location near your users)
4. Choose **Start in Test Mode** (for development)
5. Click "Create"

## Step 5: Configure Firestore Security Rules

For development, the default test mode rules allow read/write access. For production, update rules to:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /journals/{journalId} {
      allow read, write: if request.auth != null 
        && request.auth.uid == resource.data.userId;
    }
  }
}
```

## Step 6: Sync Project

After adding `google-services.json`, sync the project:
1. Click "Sync Now" in Android Studio
2. Or run: `./gradlew sync`

## Step 7: Build and Run

1. Build the project: `./gradlew assembleDebug`
2. Run on emulator or device

## Usage Examples

### User Authentication

```java
// Sign up
FirebaseAuthHelper.getInstance().signUp(
    "email@example.com", 
    "password123",
    new FirebaseAuthHelper.AuthCallback() {
        @Override
        public void onSuccess(FirebaseUser user) {
            // User created successfully
        }

        @Override
        public void onFailure(String errorMessage) {
            // Handle error
        }
    }
);

// Sign in
FirebaseAuthHelper.getInstance().signIn(
    "email@example.com", 
    "password123",
    new FirebaseAuthHelper.AuthCallback() {
        @Override
        public void onSuccess(FirebaseUser user) {
            // User signed in successfully
        }

        @Override
        public void onFailure(String errorMessage) {
            // Handle error
        }
    }
);

// Get current user ID
String userId = FirebaseAuthHelper.getInstance().getCurrentUserId();
```

### Firestore Operations

```java
// Save Journal
Journal journal = new Journal(
    null, // id (auto-generated)
    userId, // from FirebaseAuthHelper
    new Date(), // current date
    "My Journal Title",
    "Journal content here...",
    "happy" // moodType
);

FirestoreHelper.getInstance().saveJournal(
    journal,
    new FirestoreHelper.FirestoreCallback<String>() {
        @Override
        public void onSuccess(String journalId) {
            // Journal saved successfully
        }

        @Override
        public void onFailure(String errorMessage) {
            // Handle error
        }
    }
);

// Get Journal List
String userId = FirebaseAuthHelper.getInstance().getCurrentUserId();
FirestoreHelper.getInstance().getJournalList(
    userId,
    new FirestoreHelper.FirestoreCallback<List<Journal>>() {
        @Override
        public void onSuccess(List<Journal> journals) {
            // Display journals
        }

        @Override
        public void onFailure(String errorMessage) {
            // Handle error
        }
    }
);
```

## Firestore Data Structure

Collection: `journals`

Document Fields:
- `id` (String): Auto-generated document ID
- `userId` (String): Firebase Auth user ID
- `date` (Date): Journal creation date
- `title` (String): Journal title
- `content` (String): Journal content
- `moodType` (String): Mood type (e.g., "happy", "sad", "neutral")

## Troubleshooting

### Build Error: "google-services.json not found"
- Ensure `google-services.json` is placed in `app/` folder
- Sync the project after adding the file

### Authentication Error
- Ensure Email/Password provider is enabled in Firebase Console
- Check internet connection

### Firestore Permission Denied
- Check Firestore security rules
- Ensure user is authenticated before accessing data

## Next Steps

- Create login/signup UI
- Integrate authentication flow with existing UI
- Connect Firestore operations to journal features
