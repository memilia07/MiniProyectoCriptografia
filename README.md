# Mini Proyecto: Higher Order Functions en Criptografía

**Asignatura:** Programación Funcional y Reactiva

**Autor:** Maria Emilia Solano Ramirez.

## Descripción

Motor de cifrado donde la **estrategia de cifrado se pasa como parámetro** a una
función de orden superior (`procesarMensaje`). Se implementan dos métodos:

| Método | Fórmula | Para descifrar |
|--------|---------|----------------|
| **César** | `E(x, k) = (pos(x) + k) mod 26` | misma función con `-k` |
| **XOR**   | `E(x, k) = ASCII(x) ^ k`        | misma función con la misma `k` |

Los errores (mensaje vacío o nulo, claves inválidas y caracteres no soportados) se
manejan con `Option`, `Either` y `Try`, sin interrumpir el programa.

## Desarrollo

### Idea general

Siguiendo lo visto en clase sobre **efectos colaterales**, los errores no se lanzan
como excepciones: se **codifican en el valor de retorno**.

| Tipo | Se usa para | Dónde |
|------|-------------|-------|
| `Option` | puede no haber valor | `validarMensaje` |
| `Either` | puede fallar y explica por qué | validación de claves y caracteres |
| `Try`    | éxito o fallo capturado | `procesarMensaje`, `cifrarCesar`, `cifrarXOR` |

### 1. Validar el mensaje con `Option`

```scala
def validarMensaje(mensaje: String): Option[String] =
  Option(mensaje).filter(_.trim.nonEmpty)
```

`Option(null)` es `None` y `filter` descarta cadenas vacías o de solo espacios.
Devuelve `Some(texto)` si el mensaje es válido y `None` en caso contrario.

### 2. Validar claves con `Either`

```scala
def validarClaveCesar(clave: Int): Either[String, Int] =
  if (clave < -25 || clave > 25)
    Left("Clave Cesar invalida: debe estar entre -25 y 25")
  else Right(clave)

def validarClaveXOR(clave: Int): Either[String, Int] =
  if (clave < 0 || clave > 127)
    Left("Clave XOR invalida: debe estar entre 0 y 127")
  else Right(clave)
```

- César: `-25..25` (desplazar 26 equivale a no desplazar).
- XOR: `0..127`, así el resultado siempre queda dentro de ASCII.

### 3. Validar caracteres con `Either`

```scala
def validarCaracteresCesar(texto: String): Either[String, String] =
  texto.find(c => c < 'A' || c > 'Z') match {
    case Some(c) => Left(s"Caracter no soportado por Cesar: '$c'")
    case None    => Right(texto)
  }
```

`find` devuelve el primer carácter inválido. César solo acepta `A-Z` y XOR solo
caracteres ASCII (`validarCaracteresXOR`).

### 4. Funciones de cifrado (puras)

```scala
val cifradoCesar: (Char, Int) => Char = (caracter, clave) => {
  val posicion = caracter - 'A'
  val nuevaPosicion = Math.floorMod(posicion + clave, 26)
  (nuevaPosicion + 'A').toChar
}

val cifradoXOR: (Char, Int) => Char = (caracter, clave) => {
  (caracter.toInt ^ clave).toChar
}
```
`Math.floorMod` (en lugar de `%`) devuelve siempre un valor entre 0 y 25, incluso con
claves negativas; por eso descifrar César es usar `-k`. En XOR se usa el operador `^`.

### 5. Función de orden superior

```scala
def procesarMensaje(
    mensaje: String,
    clave: Int,
    funcionCifrado: (Char, Int) => Char): Try[String] =
  validarMensaje(mensaje) match {
    case None =>
      Failure(new IllegalArgumentException("El mensaje no puede ser nulo ni estar vacio"))
    case Some(texto) =>
      Try(texto.map(caracter => funcionCifrado(caracter, clave)))
  }
```

Recibe el mensaje, la clave y **la función de cifrado**, y la aplica a cada carácter
con `map`. Devuelve `Success(texto)` o `Failure(error)`.

### 6. Validar toda la entrada

```scala
def validarEntradaCesar(mensaje: String, clave: Int): Either[String, String] =
  validarMensaje(mensaje) match {
    case None =>
      Left("Mensaje nulo o vacio")
    case Some(texto) =>
      validarClaveCesar(clave).flatMap(_ => validarCaracteresCesar(texto))
  }
```

Se valida en orden: mensaje, clave y caracteres. `flatMap` sobre un `Either` solo
continúa si hay `Right`; si hay `Left`, lo devuelve sin ejecutar lo demás.
`validarEntradaXOR` es análoga.

### 7. Funciones principales

```scala
def cifrarCesar(mensaje: String, clave: Int): Try[String] =
  validarEntradaCesar(mensaje, clave) match {
    case Left(error)  => Failure(new IllegalArgumentException(error))
    case Right(texto) => procesarMensaje(texto, clave, cifradoCesar)
  }
```

Si la validación falla, se devuelve `Failure` y la función de cifrado **no se
ejecuta**. `cifrarXOR` es análoga y usa `cifradoXOR`.

## Resultados

### Caso César

Se cifra `"FUNCIONAL"` con `k = 3` y luego se descifra con `k = -3`.

F→I, U→X, N→Q, C→F, I→L, O→R, N→Q, A→D, L→O ⇒ **`IXQFLRQDO`**.
Con `k = -3` se recupera **`FUNCIONAL`**.

<img width="283" height="122" alt="image" src="https://github.com/user-attachments/assets/46bd5653-e2a4-400d-87b6-e73024fc30a3" />


### Caso XOR

Se cifra `"scala"` con `k = 5` y se vuelve a aplicar con la misma clave.

| Carácter | ASCII | XOR 5 | Resultado | Cifrado |
|----------|-------|-------|-----------|---------|
| s | 115 | 115 ⊕ 5 | 118 | v |
| c | 99  | 99 ⊕ 5  | 102 | f |
| a | 97  | 97 ⊕ 5  | 100 | d |
| l | 108 | 108 ⊕ 5 | 105 | i |
| a | 97  | 97 ⊕ 5  | 100 | d |

Resultado: **`vfdid`**. Al aplicar otra vez con `k = 5` se recupera **`scala`**.

<img width="271" height="118" alt="image" src="https://github.com/user-attachments/assets/16161fe4-e936-487d-97b7-961d0ad3f40b" />


### Manejo de errores

| Prueba | Resultado |
|--------|-----------|
| Mensaje vacío `""` | `Failure`: Mensaje nulo o vacio |
| Mensaje `null` | `Failure`: Mensaje nulo o vacio |
| `"HOLA!"` en César | `Failure`: Caracter no soportado por Cesar: '!' |
| Clave César `100` | `Failure`: Clave Cesar invalida: debe estar entre -25 y 25 |
| Clave XOR `200` | `Failure`: Clave XOR invalida: debe estar entre 0 y 127 |
| `"niño"` en XOR | `Failure`: Caracter no soportado por XOR: 'ñ' |

<img width="682" height="212" alt="image" src="https://github.com/user-attachments/assets/520b5554-dae3-42e8-b3ca-b2ea139fabe0" />


### Salida completa del programa

<img width="655" height="476" alt="image" src="https://github.com/user-attachments/assets/3569d8c1-08a3-4f5e-9558-1bd72ee9ff23" />

## Preguntas para reflexionar

**1. ¿Por qué XOR es su propia función inversa con `^`, mientras que César requiere invertir el signo de la clave?**

XOR cumple `(x ^ k) ^ k = x ^ (k ^ k) = x ^ 0 = x`: aplicar el mismo valor dos veces
devuelve cada bit a su estado original. César, en cambio, es una **suma** modular:
para deshacer `+k` hay que aplicar `-k`. Si se aplicara `+k` otra vez, el desplazamiento
sería `2k`.

**2. ¿Qué ventajas ofrece `map` sobre un bucle `for` tradicional?**

- Es declarativo: dice *qué* hacer con cada elemento, no cómo recorrer.
- No necesita variables mutables (acumuladores ni índices).
- Devuelve una **nueva** colección inmutable sin modificar la original.
- Permite pasar la lógica como función (`procesarMensaje` no sabe qué cifrado usa).
- La transformación es una función pura, fácil de probar y reutilizar.

**3. ¿Cómo ayuda el tipado estático a prevenir errores al pasar funciones como argumentos?**

El compilador verifica que la función tenga la firma exacta `(Char, Int) => Char`.
Si se pasa una con otros tipos o aridad, el error aparece **al compilar** y no al
ejecutar. Además, los tipos de retorno (`Option`, `Either`, `Try`) obligan a quien
llama a considerar el caso de fallo.

## Conclusiones

- Las funciones de orden superior permiten cambiar la estrategia de cifrado sin
  modificar `procesarMensaje`: basta con pasar otra función.
- Codificar los errores en el valor de retorno evita excepciones que interrumpan el
  programa.
- César y XOR con clave fija son cifrados didácticos y **no son seguros** para
  proteger información real.
