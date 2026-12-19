# Reglas de R8 para el APK de release de PizzeriaApp.

# Código propio de la app (módulos app, ui, data y utils): no se renombra ni se elimina.
# @Promocionable se lee por reflection (annotations/Inspector.kt), así que las clases,
# sus nombres y sus anotaciones deben llegar intactas al APK.
-keep class cl.duoc.pizzeriaapp.** { *; }
-keep @interface cl.duoc.pizzeriaapp.annotations.** { *; }

# Conserva la información de anotaciones y tipos genéricos usada por reflection.
-keepattributes *Annotation*, RuntimeVisibleAnnotations, AnnotationDefault, Signature, InnerClasses, EnclosingMethod

# Mantiene números de línea legibles en los errores del log.
-keepattributes SourceFile, LineNumberTable
