# Preserve generic type signatures (TypeToken<List<...>>) and annotations for Gson
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Keep all Gson-serialized model, assessment, cache, and quiz history data classes
-keep class com.um.climateready.core.model.** { *; }
-keep class com.um.climateready.core.util.AssessmentAttempt { *; }
-keep class com.um.climateready.core.util.AssessmentAnswerRecord { *; }
-keep class com.um.climateready.data.repository.AssessmentDraft { *; }
-keep class com.um.climateready.data.repository.CachedAiQuizBatch { *; }
-keep class com.um.climateready.data.repository.QuizHistoryEntry { *; }
-keep class com.um.climateready.data.repository.QuizQuestionReview { *; }
-keep class com.um.climateready.feature.quiz.QuizUiQuestion { *; }
-keep class com.google.gson.reflect.TypeToken
-keep class * extends com.google.gson.reflect.TypeToken
