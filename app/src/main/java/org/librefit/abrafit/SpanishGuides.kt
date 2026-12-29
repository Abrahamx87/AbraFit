/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: Spanish names and beginner guides for the exercises of the AbraFit plans.
 * Written for AbraFit (original text). Applied to the catalog when it is loaded.
 */

package org.librefit.abrafit

import org.librefit.db.entity.ExerciseDC

/**
 * A guide: steps, common mistakes and one tip. In the instructions list, mistakes start with
 * [MISTAKE] and the tip with [TIP], so the instructions page can draw each kind differently.
 */
object SpanishGuides {

    const val MISTAKE = "⚠️ "
    const val TIP = "💡 "

    private class Guide(val name: String, val steps: List<String>, val mistakes: List<String>, val tip: String)

    private fun g(name: String, steps: List<String>, mistakes: List<String>, tip: String) =
        Guide(name, steps, mistakes, tip)

    private val guides: Map<String, Guide> = mapOf(
        // ---------- Pierna ----------
        "Hack_Squat" to g(
            "Sentadilla hack (máquina)",
            listOf(
                "Pega toda la espalda al respaldo y pon los hombros bajo las almohadillas.",
                "Pies a la anchura de hombros, a media plataforma, puntas un poco hacia afuera.",
                "Quita los seguros y baja despacio (2–3 s) doblando rodillas hasta que los muslos queden paralelos o un poco más abajo.",
                "Empuja con todo el pie (sobre todo el talón) hasta casi estirar las piernas, sin bloquear las rodillas."
            ),
            listOf(
                "Despegar la espalda baja o la cadera del respaldo al bajar.",
                "Dejar que las rodillas se cierren hacia adentro al subir."
            ),
            "Pon los seguros a la altura más baja a la que llegas: así entrenas tranquilo."
        ),
        "Leg_Press" to g(
            "Prensa de piernas",
            listOf(
                "Siéntate con espalda y cadera bien pegadas al respaldo.",
                "Pies a la anchura de hombros en el centro de la plataforma.",
                "Quita los seguros y baja la plataforma despacio hasta que las rodillas formen unos 90°.",
                "Empuja con todo el pie hasta casi estirar, sin bloquear las rodillas."
            ),
            listOf(
                "Bajar tanto que la cadera se despega del asiento (redondea la espalda baja).",
                "Estirar por completo y trabar las rodillas arriba."
            ),
            "Si sientes la espalda baja, reduce el recorrido: baja solo hasta donde la cadera no se mueve."
        ),
        "Goblet_Squat" to g(
            "Sentadilla goblet",
            listOf(
                "Sostén una mancuerna o pesa rusa pegada al pecho con ambas manos.",
                "Pies un poco más abiertos que los hombros, puntas ligeramente hacia afuera.",
                "Baja sentándote entre los talones, con el pecho arriba y la espalda recta.",
                "Sube empujando el piso con todo el pie."
            ),
            listOf(
                "Levantar los talones del piso.",
                "Inclinar el torso hacia adelante y redondear la espalda."
            ),
            "Es la mejor sentadilla para aprender: el peso al frente te ayuda a mantenerte derecho."
        ),
        "Seated_Leg_Curl" to g(
            "Curl femoral sentado",
            listOf(
                "Ajusta el respaldo para que tus rodillas queden alineadas con el eje de la máquina.",
                "Baja el rodillo superior sobre los muslos para fijarte bien al asiento.",
                "Dobla las rodillas llevando los talones hacia abajo y atrás lo más que puedas.",
                "Regresa despacio (2–3 s) hasta casi estirar las piernas."
            ),
            listOf(
                "Levantar la cadera del asiento para ayudarte.",
                "Soltar el peso de golpe al regresar."
            ),
            "Inclinar un poco el torso hacia adelante estira más el femoral y lo hace trabajar mejor."
        ),
        "Leg_Extensions" to g(
            "Extensión de cuádriceps",
            listOf(
                "Ajusta el respaldo para que las rodillas queden alineadas con el eje de la máquina.",
                "El rodillo va sobre el empeine, justo arriba de los tobillos.",
                "Estira las piernas hasta arriba y aprieta el cuádriceps 1 segundo.",
                "Baja despacio hasta casi tocar el tope."
            ),
            listOf(
                "Dar patadas rápidas con impulso.",
                "Levantar la cadera del asiento."
            ),
            "Agárrate de las manijas laterales: te mantiene fijo y te deja concentrarte en el músculo."
        ),
        "Barbell_Hip_Thrust" to g(
            "Hip thrust con barra",
            listOf(
                "Apoya la parte alta de la espalda en un banco, con la barra (con almohadilla) sobre la cadera.",
                "Pies firmes en el piso, a la anchura de la cadera; las rodillas forman 90° arriba.",
                "Barbilla hacia el pecho y costillas abajo; sube la cadera apretando glúteos.",
                "Arriba aguanta 1 segundo y baja controlando."
            ),
            listOf(
                "Arquear la espalda baja para subir más (la lumbar no es la que empuja).",
                "Empujar con las puntas de los pies en vez de los talones."
            ),
            "Imagina que tu torso sube \"en bloque\" como una mesa: la fuerza sale solo de los glúteos."
        ),
        "Standing_Calf_Raises" to g(
            "Pantorrilla en máquina (de pie)",
            listOf(
                "Pon la punta de los pies en el borde de la plataforma y los hombros bajo las almohadillas.",
                "Baja los talones lo más que puedas y aguanta 1 segundo abajo, sintiendo el estiramiento.",
                "Sube de puntitas lo más alto posible.",
                "Baja despacio y repite."
            ),
            listOf(
                "Rebotar abajo y hacer medias repeticiones.",
                "Doblar las rodillas para ayudarte."
            ),
            "La pausa abajo es lo que más hace crecer la pantorrilla."
        ),

        // ---------- Pecho ----------
        "Incline_Dumbbell_Press" to g(
            "Press inclinado con mancuernas",
            listOf(
                "Banco a 30–45°. Siéntate con las mancuernas sobre los muslos y llévalas al pecho al recostarte.",
                "Junta un poco los omóplatos y apóyalos en el banco.",
                "Empuja las mancuernas hacia arriba hasta casi juntarlas.",
                "Baja despacio hasta que queden a los lados del pecho, codos a unos 45° del cuerpo."
            ),
            listOf(
                "Abrir los codos a 90° (lastima el hombro).",
                "Despegar la espalda del banco."
            ),
            "Empieza con peso ligero: controlar las mancuernas cuesta más que la máquina al inicio."
        ),
        "Barbell_Bench_Press_-_Medium_Grip" to g(
            "Press de banca con barra",
            listOf(
                "Acuéstate con los ojos debajo de la barra; agarre un poco más ancho que los hombros.",
                "Junta los omóplatos, pies firmes en el piso.",
                "Saca la barra y bájala controlada a la parte baja del pecho.",
                "Empuja hacia arriba hasta estirar los brazos."
            ),
            listOf(
                "Rebotar la barra en el pecho.",
                "Levantar la cadera del banco."
            ),
            "Si vas pesado, pide a alguien que te cuide (spotter) o usa los seguros del rack."
        ),
        "Leverage_Chest_Press" to g(
            "Press de pecho en máquina",
            listOf(
                "Ajusta el asiento para que las manijas queden a la altura de la mitad del pecho.",
                "Espalda pegada al respaldo, omóplatos juntos.",
                "Empuja las manijas hasta casi estirar los brazos.",
                "Regresa despacio hasta sentir el estiramiento en el pecho."
            ),
            listOf(
                "Asiento muy bajo o muy alto (las manijas deben quedar al nivel del pecho).",
                "Despegar la espalda para empujar."
            ),
            "Es ideal para empezar: la máquina guía el movimiento y puedes enfocarte en sentir el pecho."
        ),
        "Butterfly" to g(
            "Aperturas en máquina (peck deck)",
            listOf(
                "Ajusta el asiento para que las manijas queden a la altura del pecho.",
                "Espalda pegada al respaldo, codos ligeramente doblados.",
                "Junta las manijas al frente apretando el pecho.",
                "Abre despacio hasta sentir el estiramiento, sin pasar los hombros hacia atrás."
            ),
            listOf(
                "Doblar y estirar los codos (se vuelve un press).",
                "Abrir demasiado y forzar el hombro."
            ),
            "Piensa en \"abrazar un árbol\": el movimiento sale del pecho, no de los brazos."
        ),

        // ---------- Espalda ----------
        "Wide-Grip_Lat_Pulldown" to g(
            "Jalón al pecho",
            listOf(
                "Ajusta el rodillo para que los muslos queden bien fijos.",
                "Toma la barra un poco más ancho que los hombros.",
                "Saca el pecho y jala la barra hacia la parte alta del pecho llevando los codos hacia abajo.",
                "Sube despacio hasta estirar los brazos por completo."
            ),
            listOf(
                "Echarse muy atrás y jalar con impulso.",
                "Jalar la barra detrás de la nuca."
            ),
            "Piensa en meter los codos en las bolsas traseras del pantalón."
        ),
        "Seated_Cable_Rows" to g(
            "Remo sentado en polea",
            listOf(
                "Siéntate con las rodillas un poco dobladas y la espalda recta.",
                "Toma el agarre con los brazos estirados, hombros hacia atrás.",
                "Jala el agarre hacia el abdomen llevando los codos pegados al cuerpo.",
                "Regresa despacio estirando los brazos sin redondear la espalda."
            ),
            listOf(
                "Balancear el torso adelante y atrás para mover el peso.",
                "Encoger los hombros hacia las orejas."
            ),
            "El torso se queda quieto: solo se mueven los brazos y los omóplatos."
        ),
        "Lying_T-Bar_Row" to g(
            "Remo en T con pecho apoyado",
            listOf(
                "Recuéstate boca abajo en el apoyo, con el pecho bien pegado.",
                "Toma las manijas con los brazos estirados.",
                "Jala hacia tu abdomen juntando los omóplatos.",
                "Baja despacio hasta estirar los brazos."
            ),
            listOf(
                "Despegar el pecho del apoyo para usar impulso.",
                "Jalar solo con los brazos sin mover los omóplatos."
            ),
            "Con el pecho apoyado la espalda baja descansa: ideal si te molesta la lumbar."
        ),
        "One-Arm_Dumbbell_Row" to g(
            "Remo con mancuerna a una mano",
            listOf(
                "Apoya la mano y la rodilla del mismo lado en un banco; espalda recta y paralela al piso.",
                "Toma la mancuerna con el otro brazo estirado.",
                "Jala la mancuerna hacia la cadera, con el codo pegado al cuerpo.",
                "Baja despacio hasta estirar el brazo."
            ),
            listOf(
                "Girar el torso para subir más peso.",
                "Redondear la espalda."
            ),
            "Llévala hacia la cadera, no hacia el hombro: así trabaja más el dorsal."
        ),

        // ---------- Hombro ----------
        "Side_Lateral_Raise" to g(
            "Elevaciones laterales",
            listOf(
                "De pie, una mancuerna en cada mano a los lados, codos ligeramente doblados.",
                "Sube los brazos hacia los lados hasta la altura de los hombros.",
                "Aguanta un instante arriba.",
                "Baja despacio (2–3 s)."
            ),
            listOf(
                "Usar mucho peso y balancear el cuerpo.",
                "Subir más arriba de los hombros encogiendo el trapecio."
            ),
            "Usa poco peso: es de los ejercicios donde la técnica vale más que la carga."
        ),
        "Leverage_Shoulder_Press" to g(
            "Press de hombro en máquina",
            listOf(
                "Ajusta el asiento para que las manijas queden a la altura de los hombros.",
                "Espalda pegada al respaldo.",
                "Empuja hacia arriba hasta casi estirar los brazos.",
                "Baja despacio hasta la altura de las orejas."
            ),
            listOf(
                "Arquear la espalda baja para empujar.",
                "Bloquear los codos con fuerza arriba."
            ),
            "La máquina es más segura que la barra para aprender el press de hombro."
        ),
        "Cable_Rear_Delt_Fly" to g(
            "Aperturas posteriores en polea",
            listOf(
                "Pon las poleas a la altura de los hombros y cruza los cables (mano derecha toma el izquierdo).",
                "Brazos casi estirados al frente.",
                "Abre los brazos hacia atrás y hacia los lados hasta quedar en forma de T.",
                "Regresa despacio."
            ),
            listOf(
                "Jalar con la espalda juntando mucho los omóplatos.",
                "Usar demasiado peso."
            ),
            "Este músculo (hombro trasero) da un hombro más redondo y mejora la postura."
        ),

        // ---------- Brazos ----------
        "Dumbbell_Bicep_Curl" to g(
            "Curl de bíceps con mancuernas",
            listOf(
                "De pie, una mancuerna en cada mano, palmas al frente.",
                "Codos pegados a los costados.",
                "Sube las mancuernas doblando los codos hasta apretar el bíceps.",
                "Baja despacio hasta estirar los brazos."
            ),
            listOf(
                "Balancear el cuerpo para subir el peso.",
                "Mover los codos hacia adelante."
            ),
            "Bajar lento (2–3 s) trabaja tanto como subir."
        ),
        "Incline_Dumbbell_Curl" to g(
            "Curl inclinado con mancuernas",
            listOf(
                "Banco a 45–60°, recuéstate con los brazos colgando hacia atrás.",
                "Palmas al frente.",
                "Sube las mancuernas sin mover los codos.",
                "Baja despacio hasta estirar por completo."
            ),
            listOf(
                "Despegar la espalda del banco.",
                "Llevar los codos hacia adelante."
            ),
            "El brazo detrás del cuerpo estira el bíceps: más estímulo con menos peso."
        ),
        "Hammer_Curls" to g(
            "Curl martillo",
            listOf(
                "De pie, mancuernas a los lados con las palmas viéndose entre sí.",
                "Codos pegados al cuerpo.",
                "Sube las mancuernas manteniendo las palmas así.",
                "Baja despacio."
            ),
            listOf(
                "Balancear el torso.",
                "Girar las muñecas."
            ),
            "Trabaja el bíceps y el antebrazo: hace que el brazo se vea más grueso."
        ),
        "Triceps_Pushdown_-_Rope_Attachment" to g(
            "Extensión de tríceps en polea (cuerda)",
            listOf(
                "Polea arriba con la cuerda; tómala con las palmas viéndose entre sí.",
                "Codos pegados a los costados, torso un poco inclinado.",
                "Empuja hacia abajo hasta estirar los brazos y separa un poco la cuerda al final.",
                "Sube despacio sin mover los codos."
            ),
            listOf(
                "Despegar los codos del cuerpo.",
                "Echar el cuerpo encima para empujar."
            ),
            "Los codos son una bisagra fija: solo se mueve el antebrazo."
        ),
        "Cable_Rope_Overhead_Triceps_Extension" to g(
            "Extensión de tríceps sobre la cabeza (polea)",
            listOf(
                "Polea baja o media con cuerda; date la vuelta y lleva la cuerda detrás de la cabeza.",
                "Un pie adelante, torso un poco inclinado, codos apuntando al frente.",
                "Estira los brazos hacia adelante y arriba.",
                "Regresa despacio sintiendo el estiramiento del tríceps."
            ),
            listOf(
                "Abrir mucho los codos.",
                "Arquear la espalda baja."
            ),
            "Es de los mejores para el tríceps porque lo trabaja estirado."
        ),

        // ---------- Core ----------
        "Pallof_Press" to g(
            "Press Pallof",
            listOf(
                "Polea a la altura del pecho; ponte de lado a la máquina con el agarre en el pecho.",
                "Pies a la anchura de hombros, abdomen apretado.",
                "Empuja el agarre al frente hasta estirar los brazos sin dejar que el cuerpo gire.",
                "Aguanta 2 segundos y regresa. Luego cambia de lado."
            ),
            listOf(
                "Dejar que la polea te gire el torso.",
                "Contener la respiración todo el tiempo."
            ),
            "Entrena el abdomen a \"no moverse\": es amigable con la espalda baja."
        ),
        "Bird_Dog" to g(
            "Bird dog (perro de caza)",
            listOf(
                "En cuatro puntos: manos bajo los hombros, rodillas bajo la cadera, espalda neutra.",
                "Estira al mismo tiempo un brazo al frente y la pierna contraria atrás.",
                "Aguanta 8–10 segundos sin que la cadera se mueva.",
                "Regresa y cambia de lado."
            ),
            listOf(
                "Arquear la espalda al subir la pierna.",
                "Girar la cadera hacia un lado."
            ),
            "Parte del McGill Big 3: fortalece la zona lumbar sin cargarla."
        ),
        "Dead_Bug" to g(
            "Dead bug (bicho muerto)",
            listOf(
                "Boca arriba, brazos hacia el techo y piernas dobladas a 90°.",
                "Pega la espalda baja al piso.",
                "Baja despacio un brazo hacia atrás y la pierna contraria hacia el piso.",
                "Regresa y cambia de lado."
            ),
            listOf(
                "Despegar la espalda baja del piso.",
                "Hacerlo rápido."
            ),
            "Excelente primer ejercicio de abdomen: protege la espalda mientras aprendes."
        ),
        "Plank" to g(
            "Plancha",
            listOf(
                "Apóyate en los antebrazos y las puntas de los pies.",
                "Cuerpo en línea recta de la cabeza a los talones.",
                "Aprieta abdomen y glúteos.",
                "Aguanta el tiempo indicado respirando normal."
            ),
            listOf(
                "Dejar caer la cadera.",
                "Subir mucho la cadera."
            ),
            "Mejor 20 segundos perfectos que 1 minuto mal hecho."
        ),
        "Side_Bridge" to g(
            "Plancha lateral",
            listOf(
                "De lado, apoyado en el antebrazo con el codo bajo el hombro.",
                "Sube la cadera hasta quedar en línea recta.",
                "Aguanta 8–10 segundos.",
                "Baja y cambia de lado."
            ),
            listOf(
                "Dejar caer la cadera.",
                "Girar el torso hacia el piso."
            ),
            "Si cuesta mucho, apoya las rodillas en vez de los pies."
        ),
        // ---------- Alternativas cuando la máquina está ocupada ----------
        "Leverage_Incline_Chest_Press" to g("Press inclinado en máquina",
            listOf("Ajusta el asiento para que las manijas queden en la parte alta del pecho.", "Junta los omóplatos contra el respaldo.", "Empuja hasta casi estirar los brazos.", "Regresa despacio."),
            listOf("Despegar la espalda para empujar.", "Encoger los hombros."), "Mismo músculo que con mancuernas, sin tener que estabilizar."),
        "Dumbbell_Bench_Press" to g("Press de banca con mancuernas",
            listOf("Acuéstate con las mancuernas a los lados del pecho.", "Omóplatos juntos y pies firmes.", "Empuja hacia arriba hasta casi juntarlas.", "Baja despacio con los codos a 45°."),
            listOf("Abrir los codos a 90°.", "Levantar la cadera."), "Empieza con menos de la mitad de tu barra en cada mano."),
        "Lying_Leg_Curls" to g("Curl femoral acostado",
            listOf("Acuéstate boca abajo con las rodillas justo fuera del banco.", "El rodillo va arriba del talón.", "Dobla las rodillas llevando los talones al glúteo.", "Baja en 2 o 3 segundos."),
            listOf("Levantar la cadera.", "Soltar el peso al bajar."), "Aprieta el abdomen para no arquear la espalda baja."),
        "Seated_Calf_Raise" to g("Pantorrilla sentado",
            listOf("Punta de los pies en la plataforma y almohadilla sobre los muslos.", "Baja los talones y aguanta 1 segundo.", "Sube lo más alto que puedas.", "Baja despacio."),
            listOf("Rebotar abajo.", "Hacer medio recorrido."), "Trabaja más el sóleo; úsalo solo si la de pie está ocupada."),
        "Smith_Machine_Calf_Raise" to g("Pantorrilla en Smith",
            listOf("Pon un escalón bajo la barra y la punta de los pies en el borde.", "Baja los talones y aguanta 1 segundo.", "Sube de puntitas.", "Baja despacio."),
            listOf("Doblar las rodillas.", "Rebotar abajo."), "Si la barra te molesta en la espalda, elige otra opción."),
        "Close-Grip_Front_Lat_Pulldown" to g("Jalón con agarre cerrado",
            listOf("Fija los muslos bajo el rodillo.", "Agarre cerrado y brazos estirados arriba.", "Lleva los codos hacia abajo y al frente del pecho.", "Sube despacio hasta estirar."),
            listOf("Echarte hacia atrás.", "Jalar con impulso."), "Piensa en bajar los codos, no las manos."),
        "Leverage_Iso_Row" to g("Remo sentado en máquina",
            listOf("Pega el pecho al respaldo.", "Brazos estirados al frente.", "Jala los codos hacia atrás juntando los omóplatos.", "Regresa despacio."),
            listOf("Despegar el pecho.", "Encoger los hombros."), "Con el pecho apoyado, la espalda baja descansa."),
        "Cable_Seated_Lateral_Raise" to g("Elevación lateral en polea",
            listOf("Polea abajo y siéntate de lado.", "Codo un poco doblado.", "Sube el brazo hasta la altura del hombro.", "Baja despacio."),
            listOf("Usar impulso.", "Encoger el hombro."), "La polea mantiene la tensión también abajo."),
        "Seated_Side_Lateral_Raise" to g("Elevación lateral sentado",
            listOf("Siéntate con la espalda recta y una mancuerna en cada mano.", "Sube hasta la altura del hombro.", "Aguanta un instante.", "Baja despacio."),
            listOf("Balancear el torso.", "Subir más arriba del hombro."), "Sentado es más difícil hacer trampa: usa menos peso."),
        "Reverse_Machine_Flyes" to g("Hombro posterior en peck deck",
            listOf("Siéntate viendo al respaldo con el pecho apoyado.", "Manijas a la altura de los hombros.", "Abre los brazos hacia atrás.", "Regresa despacio."),
            listOf("Doblar mucho los codos.", "Usar demasiado peso."), "Suele ser la misma máquina del peck deck, al revés."),
        "Cable_Crossover" to g("Cruce de poleas",
            listOf("Poleas arriba y un paso al frente.", "Codos un poco doblados.", "Junta las manos frente al pecho.", "Abre despacio."),
            listOf("Convertirlo en press.", "Inclinarte demasiado."), "El movimiento sale del hombro; el codo no cambia de ángulo."),
        "Standing_Biceps_Cable_Curl" to g("Curl de bíceps en polea",
            listOf("Polea abajo con barra recta.", "Codos pegados al cuerpo.", "Sube la barra hasta apretar el bíceps.", "Baja en 2 o 3 segundos."),
            listOf("Balancear el cuerpo.", "Mover los codos al frente."), "Da un paso atrás para que el cable jale todo el recorrido."),
        "Cable_Hammer_Curls_-_Rope_Attachment" to g("Curl martillo en polea",
            listOf("Polea abajo con cuerda.", "Palmas viéndose entre sí.", "Sube sin mover los codos.", "Baja despacio."),
            listOf("Balancear el torso.", "Separar los codos."), "Mantén las muñecas firmes."),
        "Barbell_Glute_Bridge" to g("Puente de glúteo con barra",
            listOf("Acuéstate en el piso con la barra acolchada sobre la cadera.", "Pies cerca del glúteo.", "Sube la cadera apretando el glúteo.", "Aguanta 1 segundo y baja."),
            listOf("Arquear la espalda baja.", "Empujar con las puntas."), "Es el hip thrust con menos recorrido, sin necesitar banco."),
        "Machine_Hip_Thrust" to g("Hip thrust en máquina",
            listOf("Siéntate, abrocha el cinturón sobre la cadera y apoya la espalda alta en el respaldo.", "Pies en la plataforma, a la anchura de la cadera.", "Barbilla al pecho y sube la cadera empujando con los talones, hasta quedar recto de hombros a rodillas.", "Aprieta el glúteo 1 segundo y baja controlando."),
            listOf("Arquear la espalda baja para subir más.", "Empujar con las puntas de los pies."), "Si la zona lumbar trabaja más que el glúteo, baja el peso y mete las costillas."),
        "Machine_Shoulder_Military_Press" to g("Press de hombro en máquina",
            listOf("Ajusta el asiento para que las manijas queden a la altura de los hombros.", "Pega la espalda al respaldo y aprieta el abdomen.", "Empuja hacia arriba hasta casi estirar los brazos.", "Baja despacio hasta la altura de las orejas."),
            listOf("Arquear la espalda baja para empujar.", "Encoger los hombros."), "Si arqueas la espalda, baja el peso."),
        "V-Bar_Pulldown" to g("Jalón al pecho con agarre neutro",
            listOf("Pon el agarre en V y fija los muslos bajo el rodillo.", "Brazos estirados arriba, palmas viéndose entre sí.", "Lleva los codos hacia abajo, al frente del cuerpo.", "Sube despacio hasta estirar."),
            listOf("Echarte hacia atrás.", "Jalar con impulso."), "Piensa en bajar los codos, no las manos."),
        "Standing_Low-Pulley_Deltoid_Raise" to g("Laterales en polea",
            listOf("Polea abajo y ponte de lado; toma el agarre con la mano de afuera.", "Codo un poco doblado.", "Sube el brazo hacia el lado hasta la altura del hombro.", "Baja despacio. Luego cambia de brazo."),
            listOf("Usar impulso.", "Encoger el hombro."), "Usa poco peso: aquí la técnica vale más que la carga."),
        "Thigh_Adductor" to g("Aductor en máquina",
            listOf("Siéntate con la espalda pegada y las almohadillas por dentro de los muslos.", "Ajusta la apertura hasta un estiramiento cómodo.", "Cierra las piernas despacio y aprieta 1 segundo.", "Abre controlando."),
            listOf("Abrir de golpe.", "Empezar con demasiada apertura."), "Empieza ligero: esta zona se lastima si la fuerzas."),
        "Thigh_Abductor" to g("Abductor en máquina",
            listOf("Siéntate con la espalda pegada y las almohadillas por fuera de los muslos.", "Abre las piernas lo más que puedas.", "Aguanta 1 segundo.", "Cierra despacio sin que choque el peso."),
            listOf("Usar impulso.", "Despegar la espalda del respaldo."), "Trabaja el glúteo de lado, el que estabiliza la cadera."),
        "Triceps_Pushdown" to g("Extensión de tríceps en polea",
            listOf("Polea arriba con barra; tómala con las palmas hacia abajo.", "Codos pegados a los costados.", "Empuja hacia abajo hasta estirar los brazos.", "Sube despacio sin mover los codos."),
            listOf("Despegar los codos del cuerpo.", "Echar el cuerpo encima."), "Solo se mueve el antebrazo."),
        "Single-Leg_Leg_Extension" to g("Extensión de cuádriceps a una pierna",
            listOf("Misma máquina, una pierna a la vez.", "Estira hasta arriba y aprieta 1 segundo.", "Baja despacio.", "Cambia de pierna."),
            listOf("Usar impulso.", "Levantar la cadera."), "Usa menos de la mitad del peso que con las dos."),
    )

    /** Spanish name and beginner guide for the exercises that have one; others are left as they are. */
    fun apply(exercise: ExerciseDC): ExerciseDC {
        val guide = guides[exercise.id] ?: return exercise
        return exercise.copy(
            name = guide.name,
            instructions = guide.steps +
                guide.mistakes.map { MISTAKE + it } +
                listOf(TIP + guide.tip)
        )
    }

    val ids: Set<String> get() = guides.keys

    /** Same muscle, other equipment, no load on the lower back. For when the machine is taken. */
    val alternatives: Map<String, List<String>> = mapOf(
        "Hack_Squat" to listOf("Goblet_Squat", "Leg_Extensions"),
        "Incline_Dumbbell_Press" to listOf("Leverage_Incline_Chest_Press", "Leverage_Chest_Press"),
        "Barbell_Bench_Press_-_Medium_Grip" to listOf("Dumbbell_Bench_Press", "Leverage_Chest_Press"),
        "Leverage_Chest_Press" to listOf("Dumbbell_Bench_Press", "Leverage_Incline_Chest_Press"),
        "Lying_T-Bar_Row" to listOf("Leverage_Iso_Row", "Seated_Cable_Rows", "One-Arm_Dumbbell_Row"),
        "Seated_Cable_Rows" to listOf("Leverage_Iso_Row", "One-Arm_Dumbbell_Row"),
        "One-Arm_Dumbbell_Row" to listOf("Leverage_Iso_Row", "Seated_Cable_Rows"),
        "Wide-Grip_Lat_Pulldown" to listOf("V-Bar_Pulldown", "Close-Grip_Front_Lat_Pulldown"),
        "Machine_Hip_Thrust" to listOf("Barbell_Hip_Thrust", "Barbell_Glute_Bridge"),
        "Barbell_Hip_Thrust" to listOf("Machine_Hip_Thrust", "Barbell_Glute_Bridge"),
        "Leg_Extensions" to listOf("Single-Leg_Leg_Extension", "Goblet_Squat"),
        "Seated_Leg_Curl" to listOf("Lying_Leg_Curls"),
        "Side_Lateral_Raise" to listOf("Standing_Low-Pulley_Deltoid_Raise", "Seated_Side_Lateral_Raise"),
        "Butterfly" to listOf("Cable_Crossover"),
        "Reverse_Machine_Flyes" to listOf("Cable_Rear_Delt_Fly"),
        "Cable_Rear_Delt_Fly" to listOf("Reverse_Machine_Flyes"),
        "Incline_Dumbbell_Curl" to listOf("Standing_Biceps_Cable_Curl", "Dumbbell_Bicep_Curl"),
        "Hammer_Curls" to listOf("Cable_Hammer_Curls_-_Rope_Attachment", "Dumbbell_Bicep_Curl"),
        "Cable_Rope_Overhead_Triceps_Extension" to listOf("Triceps_Pushdown_-_Rope_Attachment"),
        "Standing_Calf_Raises" to listOf("Smith_Machine_Calf_Raise", "Seated_Calf_Raise"),
        "Machine_Shoulder_Military_Press" to listOf("Leverage_Shoulder_Press", "Leverage_Incline_Chest_Press"),
        "V-Bar_Pulldown" to listOf("Wide-Grip_Lat_Pulldown", "Close-Grip_Front_Lat_Pulldown"),
        "Leverage_Iso_Row" to listOf("Seated_Cable_Rows", "Lying_T-Bar_Row"),
        "Standing_Low-Pulley_Deltoid_Raise" to listOf("Side_Lateral_Raise", "Seated_Side_Lateral_Raise"),
        "Triceps_Pushdown" to listOf("Triceps_Pushdown_-_Rope_Attachment", "Cable_Rope_Overhead_Triceps_Extension"),
        "Pallof_Press" to listOf("Dead_Bug", "Plank"),
    )

    fun name(id: String): String? = guides[id]?.name
}
