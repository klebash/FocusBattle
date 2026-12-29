# Ενεργοποίηση Online Multiplayer (Supabase)

Η εφαρμογή είναι **έτοιμη** για πραγματικό online multiplayer με φίλους χρησιμοποιώντας το δωρεάν πλάνο του **Supabase**.

## 4 απλά βήματα (5 λεπτά)

### 1. Φτιάξε δωρεάν project στο Supabase
- Πήγαινε στο [https://supabase.com](https://supabase.com) και φτιάξε ένα νέο project (**Free Tier — \$0/μήνα**).

### 2. Ενεργοποίησε Anonymous Sign-In
- Στο dashboard: **Authentication → Providers → Anonymous Sign-Ins → Enable** (έτσι οι φίλοι μπαίνουν αμέσως μόνο με nickname, χωρίς password!).

### 3. Τρέξε το SQL Schema
- Πήγαινε στο **SQL Editor → New Query**.
- Κάνε copy-paste όλο το περιεχόμενο του αρχείου [supabase/schema.sql](supabase/schema.sql) και πάτησε **Run**.

### 4. Βάλε τα 2 keys στην εφαρμογή
- Πήγαινε στο **Project Settings → API**.
- Αντίγραψε το **Project URL** και το **anon public key** μέσα στο αρχείο:
  `app/src/main/java/com/focusbattle/app/data/SupabaseConfig.kt`

```kotlin
object SupabaseConfig {
    const val SUPABASE_URL: String = "https://ΤΟ-PROJECT-ΣΟΥ.supabase.co"
    const val SUPABASE_ANON_KEY: String = "ΤΟ-ANON-KEY-ΣΟΥ"
}
```

Μόλις κάνεις rebuild, το badge στο tab **Λίγκα** γίνεται αυτόματα πράσινο **`ONLINE`** και:
- Κάθε χρήστης συνδέεται αυτόματα ανώνυμα με το nickname/όνομα ομάδας του.
- Δημιουργείς λίγκα → παίρνεις **6-ψήφιο κωδικό** → τον στέλνεις στους φίλους σου για να μπουν.
- Όλες οι μεταγραφές λίγκας, τα focus λεπτά και το κοινό ταμείο συγχρονίζονται στο Supabase!
