package imc.servidor;

// Importaciones para manejo de flujos de datos binarios (primitivos como float, UTF, etc.)
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

// Importación para la comunicación de red TCP mediante Sockets
import java.net.Socket;

// Utilidades para la estampa de tiempo en el sistema de logs
import java.text.SimpleDateFormat;
import java.util.Date;

// Modelo de datos y lógica de negocio (fórmula IMC)
import imc.modelo.CalculoImc;

// Referencia a la interfaz gráfica Swing para actualizar el área de texto de logs
import imc.vistas.VentanaPrincipal;

/**
 * SubProcesoCliente:
 * Representa un hilo (Thread) dedicado para atender a un cliente TCP específico.
 * Hereda de Thread para permitir la concurrencia: múltiples clientes pueden ser atendidos
 * simultáneamente sin bloquear el hilo principal del servidor ni la interfaz gráfica.
 */
public class SubProcesoCliente extends Thread {
    // Socket que mantiene la conexión TCP bidireccional con el cliente remoto
    private Socket cliente;
    
    // Dirección IP del cliente conectado (para identificarlo en los registros)
    private String ip;
    
    // Referencia a la ventana de la interfaz gráfica para volcar los logs visualmente
    private VentanaPrincipal ventana;

    /**
     * Constructor: Inicializa la atención del cliente.
     * @param cliente Socket individual entregado por ServerSocket.accept()
     * @param v Referencia a la ventana de la aplicación para reportar logs
     */
    public SubProcesoCliente(Socket cliente, VentanaPrincipal v) {
        this.cliente = cliente;
        // Obtenemos la dirección IP del cliente a través del socket
        ip = cliente.getInetAddress().getHostAddress();
        ventana = v;
    }

    /**
     * Método run: Ciclo de vida principal del hilo.
     * Se ejecuta automáticamente al invocar el método .start() desde el servidor.
     */
    @Override
    public void run() {
        try {
            // 1. Recibe los datos (peso y altura) del cliente y calcula el IMC
            CalculoImc.Imc imc = calcularImc();
            // 2. Transmite la respuesta calculada de vuelta al cliente
            enviarRespuesta(imc);
        } catch (Exception ex) {
            // Si ocurre un error o desconexión abrupta, se registra en consola y en la interfaz
            System.out.println(log() + ex.getMessage());
            ventana.getCajaLog().append(log() + ex.getMessage() + "\n");
            try {
                // Cerramos el socket para liberar los recursos de red
                cliente.close();
            } catch (IOException ex1) {
                // Si falla al cerrar, removemos al cliente de la lista activa del servidor
                ServidorTcp.listaDeClientes.remove(ip);
            } finally {
                // Aseguramos la limpieza del cliente en la lista global
                ServidorTcp.listaDeClientes.remove(ip);
            }
        }
    }

    /**
     * calcularImc:
     * Abre el flujo de entrada (InputStream) del socket y lee los datos binarios enviados por el cliente.
     * Es una operación bloqueante: el hilo espera hasta que el cliente envíe los datos.
     * @return Objeto Imc con el resultado numérico y el mensaje diagnóstico
     * @throws Exception Si ocurre un fallo en la conexión o en la lectura
     */
    public CalculoImc.Imc calcularImc() throws Exception {
        DataInputStream input = null;
        try {
            // Abre el canal de lectura de datos primitivos sobre el socket del cliente
            input = new DataInputStream(cliente.getInputStream());

            // --- PASO 1: Lectura del Peso ---
            String msg = "Esperando el PESO: ";
            System.out.println(log() + msg);
            ventana.getCajaLog().append(log() + msg + "\n\n");

            // readFloat() bloquea la ejecución hasta recibir los 4 bytes del float
            float peso = input.readFloat();
            msg = "PESO: " + peso;
            System.out.println(log() + msg);
            ventana.getCajaLog().append(log() + msg + "\n");

            // --- PASO 2: Lectura de la Altura ---
            msg = "Esperando La Altura: ";
            System.out.println(log() + msg);
            ventana.getCajaLog().append(log() + msg + "\n");

            // readFloat() espera los 4 bytes correspondientes a la altura
            float altura = input.readFloat();
            msg = "ALTURA: " + altura;
            System.out.println(log() + msg);
            ventana.getCajaLog().append(log() + msg + "\n");

            // --- PASO 3: Cálculo del IMC ---
            CalculoImc datosImc = new CalculoImc(peso, altura);
            
            // Registro del resultado numérico
            System.out.println(log() + "IMC: " + datosImc.getImc().resultado);
            msg = "IMC: " + datosImc.getImc().resultado;
            System.out.println(log() + msg);
            ventana.getCajaLog().append(log() + msg + "\n");

            // Registro del diagnóstico médico resultante
            System.out.println(log() + "MENSAJE: " + datosImc.getImc().mensaje);
            msg = "MENSAJE: " + datosImc.getImc().mensaje;
            System.out.println(log() + msg);
            ventana.getCajaLog().append(log() + msg + "\n");

            // Retornamos el objeto con los resultados
            return datosImc.getImc();

        } catch (IOException ex) {
            String msg = "Error al caputurar datos del cliente " + ip;
            System.out.println(log() + msg);
            ventana.getCajaLog().append(log() + msg + "\n");
            throw new Exception("Error al caputurar datos del cliente " + ip);
        }
    }

    /**
     * enviarRespuesta:
     * Envía de forma asíncrona la respuesta calculada al cliente y mantiene la conexión viva
     * para seguir recibiendo más peticiones en un bucle continuo (recursión).
     * @param imc Objeto con el resultado numérico y diagnóstico
     */
    public void enviarRespuesta(CalculoImc.Imc imc) {
        // Creamos un hilo anónimo para no bloquear el flujo actual durante la transmisión
        Thread hiloResponde = new Thread() {
            @Override
            public void run() {
                DataOutputStream output = null;
                try {
                    // Abre el canal de salida de datos primitivos hacia el cliente TCP
                    output = new DataOutputStream(cliente.getOutputStream());

                    // Escribe el valor float del IMC (4 bytes) en el flujo de red
                    output.writeFloat(imc.resultado);

                    // Escribe la cadena del mensaje codificada en UTF-8
                    output.writeUTF(imc.mensaje);

                    // Logs de confirmación de envío
                    String msg = "IMC: " + imc.resultado;
                    System.out.println(log() + msg);
                    ventana.getCajaLog().append(log() + msg + "\n");

                    msg = "MENSAJE: " + imc.mensaje;
                    System.out.println(log() + msg);
                    ventana.getCajaLog().append(log() + msg + "\n");

                    // flush(): Fuerza a que todos los bytes almacenados en el búfer salgan de inmediato por la red
                    output.flush();

                    // Conexión persistente: una vez enviada la respuesta, espera una nueva petición del cliente
                    enviarRespuesta(calcularImc());

                } catch (IOException ex) {
                    // Manejo de error si el cliente se desconecta durante el envío
                    String msg = "Error al enviar datos al cliente " + ip;
                    System.out.println(log() + msg);
                    ventana.getCajaLog().append(log() + msg + "\n");
                    ServidorTcp.listaDeClientes.remove(ip);

                } catch (Exception ex) {
                    // Manejo de error general de lectura/procesamiento
                    String msg = "Error al leer datos del cliente " + ip;
                    System.out.println(log() + msg);
                    ventana.getCajaLog().append(log() + msg + "\n");
                    try {
                        cliente.close();
                    } catch (IOException ex1) {
                        ServidorTcp.listaDeClientes.remove(ip);
                    } finally {
                        ServidorTcp.listaDeClientes.remove(ip);
                    }
                }
            }
        };
        // Inicia la ejecución del hilo de respuesta
        hiloResponde.start();
    }

    // Retorna la instancia del socket cliente
    public Socket getCliente() {
        return cliente;
    }

    // Permite reasignar el socket cliente
    public void setCliente(Socket cliente) {
        this.cliente = cliente;
    }

    /**
     * log:
     * Método utilitario para generar la marca de tiempo y la IP del cliente.
     * Formato: "IP -> dd-MM-yyyy hh:mm:ss a - "
     * Ejemplo: "192.168.1.15 -> 23-08-2026 03:15:30 PM - "
     */
    public String log() {
        SimpleDateFormat f = new SimpleDateFormat("dd-MM-yyyy hh:mm:ss a");
        return ip + " -> " + f.format(new Date()) + " - ";
    }
}