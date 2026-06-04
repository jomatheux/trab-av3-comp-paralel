package wordcounter.algorithms;

import wordcounter.WordCountResult;
import org.jocl.*;
import static org.jocl.CL.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class ParallelGPU {

    private static final String KERNEL_SOURCE =
        "__kernel void countWord(\n" +
        "    __global const char* text,\n" +
        "    __global const char* word,\n" +
        "    const int textLen,\n" +
        "    const int wordLen,\n" +
        "    __global int* results\n" +
        ") {\n" +
        "    int i = get_global_id(0);\n" +
        "    if (i >= textLen) {\n" +
        "        return;\n" +
        "    }\n" +
        "    if (i + wordLen > textLen) {\n" +
        "        results[i] = 0;\n" +
        "        return;\n" +
        "    }\n" +
        "    int match = 1;\n" +
        "    for (int j = 0; j < wordLen; j++) {\n" +
        "        char tc = text[i + j];\n" +
        "        char wc = word[j];\n" +
        "        if (tc != wc) { match = 0; break; }\n" +
        "    }\n" +
        "    if (match && i > 0) {\n" +
        "        char prev = text[i - 1];\n" +
        "        if ((prev >= 'a' && prev <= 'z') || (prev >= '0' && prev <= '9'))\n" +
        "            match = 0;\n" +
        "    }\n" +
        "    if (match) {\n" +
        "        int end = i + wordLen;\n" +
        "        if (end < textLen) {\n" +
        "            char next = text[end];\n" +
        "            if ((next >= 'a' && next <= 'z') || (next >= '0' && next <= '9'))\n" +
        "                match = 0;\n" +
        "        }\n" +
        "    }\n" +
        "    results[i] = match;\n" +
        "}\n";

    @SuppressWarnings("deprecation")
    public static WordCountResult count(String filePath, String word) throws IOException {
        byte[] rawBytes = Files.readAllBytes(Paths.get(filePath));
        String text = new String(rawBytes, StandardCharsets.UTF_8).toLowerCase();
        String lowerWord = word.toLowerCase().trim();
        String fileName = Paths.get(filePath).getFileName().toString();

        byte[] textBytes = toAsciiBytes(text);
        byte[] wordBytes = toAsciiBytes(lowerWord);

        long start = System.currentTimeMillis();

        CL.setExceptionsEnabled(true);

        int[] numPlatforms = new int[1];
        clGetPlatformIDs(0, null, numPlatforms);
        if (numPlatforms[0] == 0) {
            return new WordCountResult("ParallelGPU", fileName, word, "Nenhuma plataforma OpenCL encontrada");
        }
        cl_platform_id[] platforms = new cl_platform_id[numPlatforms[0]];
        clGetPlatformIDs(platforms.length, platforms, null);

        cl_device_id device = null;
        cl_platform_id usedPlatform = null;
        outer:
        for (cl_platform_id plat : platforms) {
            // try GPU first
            for (long devType : new long[]{CL_DEVICE_TYPE_GPU, CL_DEVICE_TYPE_CPU}) {
                int[] nd = new int[1];
                try {
                    clGetDeviceIDs(plat, devType, 0, null, nd);
                } catch (CLException e) {
                    continue;
                }
                if (nd[0] > 0) {
                    cl_device_id[] devs = new cl_device_id[nd[0]];
                    clGetDeviceIDs(plat, devType, nd[0], devs, null);
                    device = devs[0];
                    usedPlatform = plat;
                    break;
                }
            }
            if (device != null) break;
        }

        if (device == null) {
            return new WordCountResult("ParallelGPU", fileName, word, "Nenhum dispositivo OpenCL encontrado");
        }

        cl_context context = null;
        cl_command_queue queue = null;
        cl_mem textBuf = null, wordBuf = null, resultBuf = null;
        cl_program program = null;
        cl_kernel kernel = null;
        int[] results = new int[textBytes.length];

        try {
            context = clCreateContext(null, 1, new cl_device_id[]{device}, null, null, null);
            queue = clCreateCommandQueue(context, device, 0, null);

            textBuf = clCreateBuffer(context,
                CL_MEM_READ_ONLY | CL_MEM_COPY_HOST_PTR,
                (long) Sizeof.cl_char * textBytes.length,
                Pointer.to(textBytes), null);

            wordBuf = clCreateBuffer(context,
                CL_MEM_READ_ONLY | CL_MEM_COPY_HOST_PTR,
                (long) Sizeof.cl_char * wordBytes.length,
                Pointer.to(wordBytes), null);

            resultBuf = clCreateBuffer(context,
                CL_MEM_WRITE_ONLY,
                (long) Sizeof.cl_int * results.length,
                null, null);

            program = clCreateProgramWithSource(context, 1, new String[]{KERNEL_SOURCE}, null, null);
            clBuildProgram(program, 0, null, null, null, null);
            kernel = clCreateKernel(program, "countWord", null);

            clSetKernelArg(kernel, 0, Sizeof.cl_mem, Pointer.to(textBuf));
            clSetKernelArg(kernel, 1, Sizeof.cl_mem, Pointer.to(wordBuf));
            clSetKernelArg(kernel, 2, Sizeof.cl_int, Pointer.to(new int[]{textBytes.length}));
            clSetKernelArg(kernel, 3, Sizeof.cl_int, Pointer.to(new int[]{wordBytes.length}));
            clSetKernelArg(kernel, 4, Sizeof.cl_mem, Pointer.to(resultBuf));

            long[] globalSize = {textBytes.length};
            clEnqueueNDRangeKernel(queue, kernel, 1, null, globalSize, null, 0, null, null);

            clEnqueueReadBuffer(queue, resultBuf, CL_TRUE, 0,
                (long) Sizeof.cl_int * results.length, Pointer.to(results), 0, null, null);

        } finally {
            if (kernel != null) clReleaseKernel(kernel);
            if (program != null) clReleaseProgram(program);
            if (textBuf != null) clReleaseMemObject(textBuf);
            if (wordBuf != null) clReleaseMemObject(wordBuf);
            if (resultBuf != null) clReleaseMemObject(resultBuf);
            if (queue != null) clReleaseCommandQueue(queue);
            if (context != null) clReleaseContext(context);
        }

        long count = 0;
        for (int r : results) count += r;

        long time = System.currentTimeMillis() - start;
        return new WordCountResult("ParallelGPU", fileName, word, count, time);
    }

    private static byte[] toAsciiBytes(String s) {
        byte[] out = new byte[s.length()];
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            out[i] = (c < 128) ? (byte) c : (byte) ' ';
        }
        return out;
    }
}
