package MiniProyecto

import scala.util.{Try, Success, Failure}

object Criptografia{

  // 1. VALIDAR MENSAJE CON OPTION
  def validarMensaje(mensaje: String): Option[String] = {
    Option(mensaje).filter(_.trim.nonEmpty)
  }
  // 2. VALIDAR CLAVES CON EITHER
  def validarClaveCesar(clave: Int): Either[String, Int] = {
    if (clave < -25 || clave > 25)
      Left("Clave Cesar invalida: debe estar entre -25 y 25")
    else
      Right(clave)
  }
  def validarClaveXOR(clave: Int): Either[String, Int] = {
    if (clave < 0 || clave > 127)
      Left("Clave XOR invalida: debe estar entre 0 y 127")
    else
      Right(clave)
  }
  // 3. VALIDAR CARACTERES CON EITHER
  def validarCaracteresCesar(texto: String): Either[String, String] = {
    texto.find(c => c < 'A' || c > 'Z') match {
      case Some(c) => Left(s"Caracter no soportado por Cesar: '$c'")
      case None    => Right(texto)
    }
  }
  def validarCaracteresXOR(texto: String): Either[String, String] = {
    texto.find(c => c.toInt > 127) match {
      case Some(c) => Left(s"Caracter no soportado por XOR: '$c'")
      case None    => Right(texto)
    }
  }
  // 4. FUNCIONES DE CIFRADO PURAS
  val cifradoCesar: (Char, Int) => Char = (caracter, clave) => {
    val posicion = caracter - 'A'
    val nuevaPosicion = Math.floorMod(posicion + clave, 26)
    (nuevaPosicion + 'A').toChar
  }

  val cifradoXOR: (Char, Int) => Char = (caracter, clave) => {
    (caracter.toInt ^ clave).toChar
  }
  // 5. FUNCION DE ORDEN SUPERIOR CON TRY
  def procesarMensaje(
                       mensaje: String,
                       clave: Int,
                       funcionCifrado: (Char, Int) => Char
                     ): Try[String] = {

    validarMensaje(mensaje) match {
      case None =>
        Failure(new IllegalArgumentException(
          "El mensaje no puede ser nulo ni estar vacio"
        ))

      case Some(texto) =>
        Try(texto.map(caracter => funcionCifrado(caracter, clave)))
    }
  }
  // 6. VALIDAR TODA LA ENTRADA CON EITHER
  def validarEntradaCesar(mensaje: String, clave: Int): Either[String, String] = {
    validarMensaje(mensaje) match {
      case None =>
        Left("Mensaje nulo o vacio")
      case Some(texto) =>
        validarClaveCesar(clave).flatMap(_ => validarCaracteresCesar(texto))
    }
  }

  def validarEntradaXOR(mensaje: String, clave: Int): Either[String, String] = {
    validarMensaje(mensaje) match {
      case None =>
        Left("Mensaje nulo o vacio")
      case Some(texto) =>
        validarClaveXOR(clave).flatMap(_ => validarCaracteresXOR(texto))
    }
  }
  // 7. FUNCIONES PRINCIPALES DE CIFRADO
  def cifrarCesar(mensaje: String, clave: Int): Try[String] = {
    validarEntradaCesar(mensaje, clave) match {
      case Left(error) =>
        Failure(new IllegalArgumentException(error))

      case Right(texto) =>
        procesarMensaje(texto, clave, cifradoCesar)
    }
  }
  def cifrarXOR(mensaje: String, clave: Int): Try[String] = {
    validarEntradaXOR(mensaje, clave) match {
      case Left(error) =>
        Failure(new IllegalArgumentException(error))

      case Right(texto) =>
        procesarMensaje(texto, clave, cifradoXOR)
    }
  }
  // 8. PRUEBAS DE CIFRADO Y DESCIFRADO
  def main(args: Array[String]): Unit = {

    println("===== CIFRADO CESAR =====")

    val mensajeCesar = "FUNCIONAL"
    val claveCesar = 3

    val cifrado1 = cifrarCesar(mensajeCesar, claveCesar)

    cifrado1 match {
      case Success(texto) =>
        println(s"Original: $mensajeCesar")
        println(s"Cifrado: $texto")
        val descifrado = cifrarCesar(texto, -claveCesar)
        descifrado match {
          case Success(resultado) =>
            println(s"Descifrado: $resultado")
          case Failure(error) =>
            println(s"Error: ${error.getMessage}")
        }
      case Failure(error) =>
        println(s"Error: ${error.getMessage}")
    }

    println("\n===== CIFRADO XOR =====")

    val mensajeXOR = "scala"
    val claveXOR = 5

    val cifrado2 = cifrarXOR(mensajeXOR, claveXOR)
    cifrado2 match {
      case Success(texto) =>
        println(s"Original: $mensajeXOR")
        println(s"Cifrado: $texto")
        val descifrado = cifrarXOR(texto, claveXOR)
        descifrado match {
          case Success(resultado) =>
            println(s"Descifrado: $resultado")

          case Failure(error) =>
            println(s"Error: ${error.getMessage}")
        }
      case Failure(error) =>
        println(s"Error: ${error.getMessage}")
    }

    // 9. PRUEBAS DE MANEJO DE ERRORES
    println("\n===== PRUEBAS DE ERRORES =====")

    val pruebas = List(
      cifrarCesar("", 3),
      cifrarCesar(null, 3),
      cifrarCesar("HOLA!", 3),
      cifrarCesar("ABC", 100),
      cifrarXOR("scala", 200),
      cifrarXOR("niño", 5)
    )

    pruebas.foreach {
      case Success(resultado) =>
        println(s"Resultado: $resultado")
      case Failure(error) =>
        println(s"Error capturado: ${error.getMessage}")
    }
  }
}


