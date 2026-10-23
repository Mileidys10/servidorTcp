package imc;

// Importación de la interfaz gráfica principal de la aplicación
import imc.vistas.VentanaPrincipal;

/**
 * Guía básica de Desarrollo de sistemas distribuidos usando Socket TCP y Java.
 * Docente: John Carlos Arrieta Arrieta
 * 
 * Clase Principal:
 * Es el punto de entrada (Entry Point) del programa del Servidor.
 * Su función principal es instanciar la interfaz gráfica y ponerla a disposición del usuario.
 */
public class Principal {

    /**
     * Método main: Punto de inicio de la aplicación en la Máquina Virtual de Java (JVM).
     * @param args Argumentos de la línea de comandos (no utilizados en este caso).
     */
    public static void main(String[] args) {
        // 1. Instancia la ventana gráfica del servidor (diseñada con Swing)
        VentanaPrincipal v = new VentanaPrincipal();

        // 2. Centra la ventana automáticamente en el medio de la pantalla del monitor
        // Pasar 'null' a setLocationRelativeTo posiciona la ventana en el centro del escritorio
        v.setLocationRelativeTo(null);

        // 3. Hace visible la ventana para que el usuario pueda interactuar con los botones de Iniciar/Detener servidor
        v.setVisible(true);
    }
}