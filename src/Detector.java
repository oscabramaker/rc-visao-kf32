package rc;
import android.content.Context;
import java.io.*;
import java.nio.*;
import java.util.*;
import org.tensorflow.lite.Interpreter;

final class Detector {
    static final String[] names=("Pessoa|Bicicleta|Carro|Moto|Avião|Ônibus|Trem|Caminhão|Barco|Semáforo|Hidrante|?|Pare|Parquímetro|Banco|Pássaro|Gato|Cachorro|Cavalo|Ovelha|Vaca|Elefante|Urso|Zebra|Girafa|?|Mochila|Guarda-chuva|?|?|Bolsa|Gravata|Mala|Disco|Esquis|Snowboard|Bola|Pipa|Taco|Luva|Skate|Prancha|Raquete|Garrafa|?|Taça|Copo|Garfo|Faca|Colher|Tigela|Banana|Maçã|Sanduíche|Laranja|Brócolis|Cenoura|Cachorro-quente|Pizza|Rosquinha|Bolo|Cadeira|Sofá|Planta|Cama|?|Mesa|?|?|Vaso sanitário|?|TV|Notebook|Mouse|Controle|Teclado|Celular|Micro-ondas|Forno|Torradeira|Pia|Geladeira|?|Livro|Relógio|Vaso|Tesoura|Pelúcia|Secador|Escova").split("[|]");
    private final ByteBuffer model;
    private final Interpreter net;
    private final ByteBuffer input=ByteBuffer.allocateDirect(270000).order(ByteOrder.nativeOrder());
    Detector(Context c)throws IOException{
        model=ByteBuffer.allocateDirect(4185175).order(ByteOrder.nativeOrder());
        try(InputStream s=c.getAssets().open("rc_ssd.tflite")){
            byte[] temp=new byte[32768];int n;
            while((n=s.read(temp))>0)model.put(temp,0,n);
        }
        model.rewind();
        net=new Interpreter(model,new Interpreter.Options().setNumThreads(2));
    }
    void find(byte[] rgb,Vision.Result r){
        input.rewind();input.put(rgb);input.rewind();
        Map<Integer,Object> out=new HashMap<>();
        out.put(0,r.boxes);out.put(1,r.classes);out.put(2,r.scores);out.put(3,r.count);
        net.runForMultipleInputsOutputs(new Object[]{input},out);
    }
    void close(){net.close();}
}
