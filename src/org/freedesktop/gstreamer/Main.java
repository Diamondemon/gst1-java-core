package org.freedesktop.gstreamer;

import org.freedesktop.gstreamer.elements.AppSrc;
import org.freedesktop.gstreamer.lowlevel.MainLoop;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) {
        Gst.init();
        final MainLoop loop = new MainLoop();
        ByteBuffer imgBuff = ByteBuffer.allocate(1920*1080*3);
        try (InputStream is = Files.newInputStream(Paths.get("/home/julien/Images/Wallpapers/juju_azura.bmp"));) {
            int read = is.read(imgBuff.array());
            imgBuff.rewind();
            System.out.println(read);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        BufferPool testPool1 = new BufferPool();
        testPool1.setParams(null, 1920*1080*3, 10, 10);
        testPool1.setActive(true);
        Buffer buffer = testPool1.acquireBufferUsingMap();
        testPool1.releaseBuffer(buffer);

        AppSrc source = (AppSrc)ElementFactory.make("appsrc", "app-source");
        Element decoder = ElementFactory.make("fakesink", "decoder");
        //Element converter = ElementFactory.make("audioconvert", "converter");
        // The encoder element determines your output format.
        //Element encoder = ElementFactory.make("wavenc", "wavenc");
        //Element encoder = ElementFactory.make("lamemp3enc", "mp3enc");
        //AppSink sink = (AppSink)ElementFactory.make("appsink", "audio-output");

        Pipeline pipe = new Pipeline();
        // We connect to EOS and ERROR on the bus for cleanup and error messages.
        Bus bus = pipe.getBus();
        bus.connect(new Bus.EOS() {

            @Override
            public void endOfStream(GstObject source) {
                System.out.println("Reached end of stream");
                loop.quit();
            }

        });

        bus.connect(new Bus.ERROR() {

            @Override
            public void errorMessage(GstObject source, int code, String message) {
                System.out.println("Error detected");
                System.out.println("Error source: " + source.getName());
                System.out.println("Error code: " + code);
                System.out.println("Message: " + message);
                loop.quit();
            }
        });

        source.set("emit-signals", true);
        source.connect(new AppSrc.NEED_DATA() {

            //private final ByteBuffer bb = ByteBuffer.wrap(soundBytes);

            private int counter = 0;

            @Override
            public void needData(AppSrc elem, int size) {
                if (counter < 20) {
                    System.out.println("needData: size = " + size);
                    //byte[] tempBuffer;
                    Buffer buf = testPool1.acquireBuffer();
                    //int copyLength = Math.min(bb.remaining(), size);
                    //tempBuffer = new byte[copyLength];
                    //buf = new Buffer(copyLength);
                    //bb.get(tempBuffer);
                    // System.out.println("Temp Buffer remaining bytes: " + bb.remaining());
                    buf.map(true).put(imgBuff);
                    imgBuff.rewind();
                    elem.pushBuffer(buf);
                    ++counter;
                } else {
                    elem.endOfStream();
                }
            }
        });

        // We connect to NEW_SAMPLE and NEW_PREROLL because either can come up
        // as sources of data, although usually just one does.
        /*sink.set("emit-signals", true);
        // sync=false lets us run the pipeline faster than real (based on the file)
        // time
        sink.set("sync", false);
        sink.connect(new AppSink.NEW_SAMPLE() {
            @Override
            public FlowReturn newSample(AppSink elem) {
                Sample sample = elem.pullSample();
                ByteBuffer bytes = sample.getBuffer().map(false);
                try {
                    output.write(bytes);
                } catch (Exception e) {
                    System.err.println(e);
                }
                sample.dispose();
                return FlowReturn.OK;
            }
        });

        sink.connect(new AppSink.NEW_PREROLL() {

            @Override
            public FlowReturn newPreroll(AppSink elem) {
                Sample sample = elem.pullPreroll();
                ByteBuffer bytes = sample.getBuffer().map(false);
                try {
                    output.write(bytes);
                } catch (Exception e) {
                    System.err.println(e);
                }
                sample.dispose();
                return FlowReturn.OK;
            }
        });*/

        pipe.addMany(source, decoder/* converter, encoder, sink */);
        source.link(decoder);
        //converter.link(encoder);
        //encoder.link(sink);
        /*decoder.connect(new Element.PAD_ADDED() {

            @Override
            public void padAdded(Element element, Pad pad) {
                System.out.println("Dynamic pad created, linking decoder/converter");
                System.out.println("Pad name: " + pad.getName());
                System.out.println("Pad type: " + pad.getTypeName());
                Pad sinkPad = converter.getStaticPad("sink");
                try {
                    pad.link(sinkPad);
                    System.out.println("Pad linked.");
                } catch (PadLinkException ex) {
                    System.out.println("Pad link failed : " + ex.getLinkResult());
                }
            }

        });*/

        System.out.println("Playing...");
        pipe.play();
        System.out.println("Running...");
        loop.run();
        System.out.println("Returned, stopping playback");
        pipe.stop();
        System.out.println(testPool1.bufferMap.size());
        testPool1.setActive(false);
        Gst.deinit();
        Gst.quit();

        //output.close();
    }
}
