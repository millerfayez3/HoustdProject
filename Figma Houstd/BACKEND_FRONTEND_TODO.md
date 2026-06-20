# Houstd Backend + Frontend Handoff Todo

## Goal
Replace the remaining local/demo behavior with API-backed flows so the Android app can be deployed cleanly against the Laravel backend.

## Already Connected
- Auth login/register/OTP in `app/src/main/java/com/houstd/app/data/repository/HoustdRepository.kt`
- Student listings and booking creation in `app/src/main/java/com/houstd/app/ui/student/PropertyDetailActivity.kt`
- Owner stats, owner units, owner requests, and admin bookings/stats in the Retrofit layer
- Backend student booking/payment route in `Houstd_API/routes/api.php`

## Backend Work Still Needed
- Add backend endpoints for notifications, favorites, and reviews so the UI stops relying on `LocalRepository` and `MockData`
- Add backend profile update and password change endpoints for `EditProfileActivity`
- Add backend chat persistence for student/owner/admin chat screens
- Add backend upload support for payment proof screenshots if the proof flow should be fully server-backed
- Add API support for marking notifications as read

## Frontend Work Still Needed
- Replace `MockData`/`LocalRepository` data sources in these screens:
- `app/src/main/java/com/houstd/app/ui/common/NotificationsActivity.kt`
- `app/src/main/java/com/houstd/app/ui/student/fragment/FavoritesFragment.kt`
- `app/src/main/java/com/houstd/app/ui/chat/ChatFragment.kt`
- `app/src/main/java/com/houstd/app/ui/chat/AdminChatInboxFragment.kt`
- `app/src/main/java/com/houstd/app/ui/owner/fragment/OwnerReviewsFragment.kt`
- Wire `EditProfileActivity` and `ChangePasswordActivity` to backend profile routes
- Replace the last remaining demo fallback reads in `LocalRepository.kt`

## Cleanup Targets
- Remove any remaining personal-looking placeholder names from `app/src/main/java/com/houstd/app/data/mock/MockData.kt`
- Keep `API_BASE_URL` configurable through Gradle properties in `app/build.gradle`
- Keep session values blank by default instead of inventing user names in `PrefsManager.kt`

## Suggested Order
1. Finish notifications, favorites, and profile APIs
2. Move chat storage to the backend
3. Upload payment proof screenshots
4. Remove `LocalRepository` fallback paths
5. Seed production-safe demo accounts for testing

## Deployment Checklist
- Confirm Laravel migrations run cleanly
- Verify login works with real backend users
- Test booking, payment, owner approval, and admin review flows end to end
- Build the Android app with the correct `API_BASE_URL`
