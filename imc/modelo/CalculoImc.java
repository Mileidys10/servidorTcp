package imc.modelo;


import java.io.Serializable;


public class CalcoImcul implements Serializable {
    // Peso del individuo en kilogramos (kg)
    private float peso;
    
    // Altura/estatura del individuo en metros (m)
    private float altura;

    /**
     * Clase interna estática Imc:
     * Estructura DTO (Data Transfer Object) simple para empaquetar tanto el valor numérico
     * del IMC como el mensaje de diagnóstico médico resultante.
     */
    public static class Imc {
        // Valor numérico flotante del IMC calculado
        public float resultado;
        
        // Mensaje descriptivo / diagnóstico del estado del paciente
        public String mensaje;
    }

    // Instancia que contendrá el resultado del cálculo
    private Imc imc;

    // Constructor por defecto / vacío
    public CalculoImc() { }

    /**
     * Constructor con parámetros:
     * Inicializa los valores de peso y altura para el cálculo.
     * @param peso Peso en kilogramos (ej: 70.5f)
     * @param altura Altura en metros (ej: 1.75f)
     */
    public CalculoImc(float peso, float altura) {
        this.peso = peso;
        this.altura = altura;
    }

    /**
     * getImc:
     * Aplica la fórmula médica oficial del IMC: Peso / (Altura ^ 2).
     * Evalúa los rangos estándar de la Organización Mundial de la Salud (OMS)
     * y genera el diagnóstico correspondiente.
     * 
     * @return Objeto Imc con el valor numérico y el diagnóstico en texto
     */
    public Imc getImc() {
        // Creamos una nueva instancia del resultado
        imc = new Imc();

        // Validación de datos: el peso y la altura deben ser estrictamente positivos
        if (peso <= 0 || altura <= 0) {
            imc.mensaje = "ERROR: El peso y la altura deben ser mayores que 0";
            return imc;
        } else {
            // Fórmula matemática: IMC = peso / (altura * altura)
            imc.resultado = peso / (altura * altura);

            // Clasificación por rangos de IMC:
            // 1. Menor a 18.5 -> Bajo peso / Desnutrición
            if (imc.resultado < 18.5) {
                imc.mensaje = "Debes consultar un Medico, tu peso es muy bajo";
            } 
            // 2. Entre 18.5 y 24.9 -> Peso Normal / Saludable
            else if (imc.resultado >= 18.5 && imc.resultado <= 24.9) {
                imc.mensaje = "Estas bien de peso";
            } 
            // 3. Entre 25.0 y 29.9 -> Sobrepeso
            else if (imc.resultado > 24.9 && imc.resultado <= 29.9) {
                imc.mensaje = "Debes bajar un poco de peso";
            } 
            // 4. Mayor o igual a 30.0 -> Obesidad
            else {
                imc.mensaje = "Debes consultar un Medico, tu peso es muy alto";
            }
            
            // Retorna el objeto empaquetado con el número y el diagnóstico
            return imc;
        }
    }

    // Retorna el peso asignado
    public float getPeso() {
        return peso;
    }

    // Asigna o modifica el peso
    public void setPeso(float peso) {
        this.peso = peso;
    }

    // Retorna la altura asignada
    public float getAltura() {
        return altura;
    }

    // Asigna o modifica la altura
    public void setAltura(float altura) {
        this.altura = altura;
    }
}
