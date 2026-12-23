package com.ssomar.score.commands.runnable;

import java.io.*;
import java.util.Base64;

public class ActionInfoSerializer {

    /**
     * Write the object to a Base64 string.
     */
    public static String toString(Serializable o) throws IOException {;
        /* ActionInfo itself cannot be serialized safely, see SavedActionInfo */
        if (o instanceof ActionInfo) o = new SavedActionInfo((ActionInfo) o);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(o);
        oos.close();
        return Base64.getEncoder().encodeToString(baos.toByteArray());
    }

    /**
     * Read the object from Base64 string.
     */
    public static Object fromString(String s) throws IOException, ClassNotFoundException {
        byte[] data = Base64.getDecoder().decode(s);
        ObjectInputStream ois = new ObjectInputStream(
                new ByteArrayInputStream(data));
        Object o = ois.readObject();
        ois.close();
        /* Rows written by the previous versions hold the ActionInfo itself */
        return o instanceof SavedActionInfo ? ((SavedActionInfo) o).toActionInfo() : o;
    }

}
