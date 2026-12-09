# Extra shrinker rules for the release build.
#
# Nothing is needed at the moment:
#  - the JNI classes of :engine and :vision are kept by the default Android rules (they keep the names
#    of classes with `native` methods);
#  - the libraries the app uses ship their own rules.
#
# If a release build crashes with ClassNotFoundException or NoSuchMethodError while the debug build
# works, add a -keep rule for that class here.
