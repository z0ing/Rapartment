import io.minio.BucketExistsArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 往对象存储批量灌对象的临时工具——本机没有 Docker 也没有 mc，而 curl 的 --aws-sigv4
 * 对含中文的对象键签名对不上，所以走 SDK。
 *
 * 环境变量：MINIO_ENDPOINT / MINIO_ACCESS_KEY / MINIO_SECRET_KEY / MINIO_BUCKET
 * （凭据不进命令行参数，Windows 的进程列表是全局可见的）
 *
 *   上传：stdin 每行「本地路径<TAB>对象键」
 *     java -cp "<minio 及其依赖>" deploy/verify/MinioPut.java < map.tsv
 *   放开某个前缀的匿名读：
 *     java -cp "<同上>" deploy/verify/MinioPut.java --public-prefix images/
 *
 * --public-prefix 只给指定前缀开匿名 GetObject，不是整桶公开：
 * 同一个桶里的 contract/ 必须保持私有（合同含身份证与手机号）。
 */
public class MinioPut {

    public static void main(String[] args) throws Exception {
        String endpoint = env("MINIO_ENDPOINT"), access = env("MINIO_ACCESS_KEY"),
                secret = env("MINIO_SECRET_KEY"), bucket = env("MINIO_BUCKET");
        if (endpoint == null || access == null || secret == null || bucket == null) {
            throw new IllegalStateException("MINIO_ENDPOINT / MINIO_ACCESS_KEY / MINIO_SECRET_KEY / MINIO_BUCKET 四个环境变量要先导出");
        }
        MinioClient client = MinioClient.builder().endpoint(endpoint).credentials(access, secret).build();
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            throw new IllegalStateException("桶不存在：" + bucket);
        }
        if (args.length == 2 && "--public-prefix".equals(args[0])) {
            setPublicReadForPrefix(client, bucket, args[1]);
            return;
        }
        uploadAll(client, bucket);
    }

    private static void uploadAll(MinioClient client, String bucket) throws Exception {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        int count = 0;
        long bytes = 0;
        while ((line = in.readLine()) != null) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\t");
            if (parts.length != 2) throw new IllegalArgumentException("每行必须是「本地路径<TAB>对象键」: " + line);
            byte[] content = Files.readAllBytes(Path.of(parts[0]));
            String key = parts[1];
            String contentType = URLConnection.guessContentTypeFromName(key);
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .stream(new ByteArrayInputStream(content), content.length, -1)
                    .build());
            count++;
            bytes += content.length;
        }
        System.out.println("上传对象数: " + count + "，合计 " + (bytes / 1024) + " KiB");
    }

    /** 只放开该前缀下的对象读，桶其余部分仍私有 */
    private static void setPublicReadForPrefix(MinioClient client, String bucket, String prefix) throws Exception {
        String policy = """
                {
                  "Version": "2012-10-17",
                  "Statement": [
                    {
                      "Effect": "Allow",
                      "Principal": {"AWS": ["*"]},
                      "Action": ["s3:GetObject"],
                      "Resource": ["arn:aws:s3:::%s/%s*"]
                    }
                  ]
                }
                """.formatted(bucket, prefix);
        client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
        System.out.println("已对 " + bucket + "/" + prefix + "* 开放匿名只读（其余前缀不受影响）");
    }

    private static String env(String key) {
        return System.getenv(key);
    }
}
