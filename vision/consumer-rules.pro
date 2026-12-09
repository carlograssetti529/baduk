# Used by every app that includes this module (R8 reads it when it shrinks the app).
# The C++ side finds these functions by their exact names, so they must not be renamed or removed.
-keep class com.baduklens.vision.internal.RecognizerNative { *; }
