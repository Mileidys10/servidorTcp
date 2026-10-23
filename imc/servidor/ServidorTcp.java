package imc.servidor;

// Manejo de colores para retroalimentación visual en la interfaz de usuario
import java.awt.Color;
import java.io.IOException;

// Clases centrales de Java Networking:
// ServerSocket: Escucha en un puerto y acepta conexiones entrantes
// Socket: Representa la conexión individual establecida con un cliente
import java.net.ServerSocket;
import java.net.Socket;

// Utilidades para formateo de fechas en los registros de auditoría/logs
import java.text.SimpleDateFormat;
import java.util.Date;

// Colecciones para registrar y administrar los clientes conectados en tiempo real
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

// Referencia a la ventana de la interfaz gráfica
import imc.vistas.VentanaPrincipal;

/**
 * ServidorTcp:
 * Es el núcleo del servicio de red. Hereda de Thread para ejecutarse en segundo plano
 * y no congelar la interfaz gráfica de usuario mientras espera clientes.
 * Administra el ciclo de vida del ServerSocket (apertura, escucha, aceptación y cierre).
 */
public class ServidorTcp extends Thread {
    // Mapa estático que almacena todos los clientes conectados actualmente: Clave = IP, Valor = Hilo del Cliente
    public static Map<String, SubProcesoCliente> listaDeClientes;
    
    // Bandera booleana que controla el bucle de escucha del servidor (true = escuchando, false = detenido)
    private Boolean estado;
    
    // Puerto de red TCP por defecto en el que escuchará el servidor (9007)
    private Integer puerto = 9007;
    
    // Objeto ServerSocket del sistema operativo que reserva el puerto y escucha peticiones
    private ServerSocket servicio;

    // Referencia a la interfaz gráfica para reportar estados y logs
    private VentanaPrincipal ventana;

    /**
     * Constructor del Servidor:
     * @param puerto Número de puerto TCP personalizado (si es null o 0, usa 9007)
     * @param v Referencia a la ventana principal
     */
    public ServidorTcp(Integer puerto, VentanaPrincipal v) {
        if (puerto != null && puerto != 0) {
            this.puerto = puerto;
        }
        ventana = v;
        // Inicializa el contenedor en memoria para los clientes
        listaDeClientes = new HashMap<>();
    }

    /**
     * Método run: Se ejecuta en un hilo separado al invocar servidorTcp.start().
     * Inicia el proceso de escucha del socket del servidor.
     */
    @Override
    public void run() {
        super.run();
        iniciarServicio();
    }

    /**
     * iniciarServicio:
     * Abre el puerto, actualiza la GUI a "ONLINE" y entra en un bucle infinito
     * esperando conexiones con servicio.accept().
     */
    public void iniciarServicio() {
        try {
            // 1. Reservar y abrir el puerto TCP en el sistema operativo
            servicio = new ServerSocket(puerto);
            estado = true;

            // 2. Actualizar controles visuales de la interfaz gráfica
            ventana.getBtnIniciar().setText("DETENER");
            ventana.getTxtEstado().setText("ONLINE");
            ventana.getTxtEstado().setForeground(Color.green);
            ventana.getBtnIniciar().setForeground(Color.RED);

            // 3. Registrar en logs que el servidor está listo
            String msg = log() + "Servidor disponible en el Puerto " + puerto;
            System.out.println(msg);
            ventana.getCajaLog().append(msg + "\n");

            // 4. Bucle principal de atención de clientes
            while (estado) {
                // accept(): Operación BLOQUEANTE. El hilo se pausa aquí hasta que un cliente se conecta
                Socket cliente = servicio.accept();

                // Obtenemos la IP del cliente recién conectado
                String ip = cliente.getInetAddress().getHostAddress();
                msg = log() + "Cliente " + ip + " conectado";
                System.out.println(msg + "\n");
                ventana.getCajaLog().append(msg + "\n");

                // Creamos un hilo de atención dedicado exclusivamente a este cliente
                SubProcesoCliente atencion = new SubProcesoCliente(cliente, ventana);

                // Guardamos al cliente en el mapa de clientes activos
                ServidorTcp.listaDeClientes.put(ip, atencion);

                // Iniciamos el hilo del cliente (llama a su método run() en paralelo)
                atencion.start();
            }
        } catch (IOException ex) {
            // Si el puerto ya está ocupado o ocurre un error al abrir el socket
            String msg = log() + "ERROR al abrir el puerto " + puerto;
            System.out.println(msg);
            ventana.getCajaLog().append(msg + "\n");
            ventana.getBtnIniciar().setText("INICIAR");
            ventana.getTxtEstado().setText("OFF LINE");
        }
    }

    /**
     * detenerServicio:
     * Detiene el servidor, desconecta de manera ordenada a todos los clientes activos
     * y libera el puerto en el sistema operativo cerrando el ServerSocket.
     */
    public void detenerServicio() {
        if (estado) {
            // 1. Cambia el estado a false para salir del bucle while
            estado = false;

            // 2. Restaura los textos y colores en la interfaz gráfica
            ventana.getBtnIniciar().setText("INICIAR");
            ventana.getBtnIniciar().setForeground(Color.GREEN);
            ventana.getTxtEstado().setText("OFF LINE");
            ventana.getTxtEstado().setForeground(Color.RED);

            // 3. Itera sobre cada cliente activo para cerrar su socket individualmente
            ServidorTcp.listaDeClientes.entrySet().stream().map(new Function<Map.Entry<String, SubProcesoCliente>, String>() {
                @Override
                public String apply(Map.Entry<String, SubProcesoCliente> elemento) {
                    String ip = elemento.getKey();
                    SubProcesoCliente cliente = elemento.getValue();
                    String msg = log() + "Desconectando cliente " + ip;
                    System.out.println(msg);
                    ventana.getCajaLog().append(msg + "\n");
                    try {
                        // Cierra el socket del cliente
                        cliente.getCliente().close();
                        cliente = null;
                        ServidorTcp.listaDeClientes.remove(elemento);
                        msg = log() + "Cliente desconectado" + ip;
                        System.out.println(msg);
                        ventana.getCajaLog().append(msg + "\n");
                    } catch (IOException ex) {
                        cliente = null;
                        ServidorTcp.listaDeClientes.remove(elemento);
                        msg = log() + "Cliente desconectado" + ip;
                        System.out.println(msg);
                        ventana.getCajaLog().append(msg + "\n");
                    }
                    return ip;
                }
            }).forEachOrdered(ip -> {
                System.out.println("cliente " + ip + " Desconectado");
            });

            // 4. Cierra el ServerSocket principal para liberar el puerto 9007
            try {
                servicio.close();
            } catch (IOException ex) {
                String msg = log() + "ERROR no se puede cerrar el Puerto " + puerto;
                System.out.println(msg);
                ventana.getCajaLog().append(msg + "\n");
            }
        }
    }

    /**
     * log:
     * Genera la estampa de tiempo para los mensajes del servidor en formato:
     * "dd-MM-yyyy hh:mm:ss a - "
     */
    public String log() {
        SimpleDateFormat f = new SimpleDateFormat("dd-MM-yyyy hh:mm:ss a");
        return f.format(new Date()) + " - ";
    }
}