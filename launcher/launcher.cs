using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Threading;
using System.Windows.Forms;

[assembly: AssemblyTitle("多点轮流连点器")]
[assembly: AssemblyProduct("多点轮流连点器")]
[assembly: AssemblyVersion("1.0.0.0")]
[assembly: AssemblyFileVersion("1.0.0.0")]

static class Program
{
    // 缓存目录版本：解压目录为 %LOCALAPPDATA%\MultiClicker\app-<AppVersion>。
    // 只要内嵌的 app.zip 内容变了就必须递增，避免复用旧目录里的旧版程序（app-1.0.0 曾残留过键3版）。
    private const string AppVersion = "1.0.1";
    private const string LegacyCacheVersion = "1.0.0";

    [STAThread]
    private static void Main()
    {
        string baseDir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "MultiClicker");
        string appDir = Path.Combine(baseDir, "app-" + AppVersion);
        string appExe = Path.Combine(appDir, "MultiClicker.exe");
        string appJar = Path.Combine(appDir, "app", "multi-clicker.jar");

        try
        {
            if (!File.Exists(appExe) || !File.Exists(appJar))
            {
                ExtractWithProgress(baseDir, appDir);
                MigrateLegacyConfig(baseDir, appDir);
            }
            Process.Start(new ProcessStartInfo
            {
                FileName = appExe,
                WorkingDirectory = appDir,
                UseShellExecute = true
            });
        }
        catch (Exception ex)
        {
            MessageBox.Show("启动失败：" + ex.Message, "多点轮流连点器",
                    MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    /// <summary>旧缓存目录里的坐标配置拷贝到新缓存目录，避免升级后首次启动配置丢失</summary>
    private static void MigrateLegacyConfig(string baseDir, string appDir)
    {
        try
        {
            string legacy = Path.Combine(baseDir, "app-" + LegacyCacheVersion, "multi-clicker-points.txt");
            string target = Path.Combine(appDir, "multi-clicker-points.txt");
            if (File.Exists(legacy) && !File.Exists(target))
            {
                File.Copy(legacy, target);
            }
        }
        catch (Exception)
        {
            // 配置迁移失败不影响启动
        }
    }

    private static void ExtractWithProgress(string baseDir, string appDir)
    {
        Directory.CreateDirectory(baseDir);

        Form form = new Form();
        form.Text = "多点轮流连点器";
        form.FormBorderStyle = FormBorderStyle.FixedDialog;
        form.StartPosition = FormStartPosition.CenterScreen;
        form.MaximizeBox = false;
        form.MinimizeBox = false;
        form.ClientSize = new Size(360, 96);
        form.TopMost = true;
        form.Font = new Font("Microsoft YaHei UI", 9f);

        Label label = new Label();
        label.Text = "首次启动，正在解压运行环境…";
        label.AutoSize = false;
        label.SetBounds(16, 16, 328, 20);
        form.Controls.Add(label);

        ProgressBar bar = new ProgressBar();
        bar.SetBounds(16, 48, 328, 20);
        bar.Minimum = 0;
        bar.Maximum = 100;
        form.Controls.Add(bar);

        Exception error = null;

        form.Shown += delegate
        {
            Thread worker = new Thread((ThreadStart)delegate
            {
                try
                {
                    string temp = Path.Combine(baseDir, "tmp-" + Guid.NewGuid().ToString("N"));
                    Directory.CreateDirectory(temp);
                    using (Stream stream = Assembly.GetExecutingAssembly().GetManifestResourceStream("app.zip"))
                    {
                        if (stream == null)
                        {
                            throw new Exception("程序内缺少运行环境数据");
                        }
                        using (ZipArchive zip = new ZipArchive(stream, ZipArchiveMode.Read))
                        {
                            int total = zip.Entries.Count;
                            int done = 0;
                            foreach (ZipArchiveEntry entry in zip.Entries)
                            {
                                string raw = entry.FullName;
                                string name = raw.Replace('/', Path.DirectorySeparatorChar);
                                string dest = Path.Combine(temp, name);
                                if (raw.EndsWith("/") || raw.EndsWith("\\"))
                                {
                                    Directory.CreateDirectory(dest);
                                }
                                else
                                {
                                    Directory.CreateDirectory(Path.GetDirectoryName(dest));
                                    entry.ExtractToFile(dest, true);
                                }
                                done++;
                                int percent = total == 0 ? 100 : (int)(done * 100L / total);
                                form.BeginInvoke((Action)delegate { bar.Value = percent; });
                            }
                        }
                    }
                    if (Directory.Exists(appDir))
                    {
                        Directory.Delete(appDir, true);
                    }
                    Directory.Move(temp, appDir);
                }
                catch (Exception ex)
                {
                    error = ex;
                }
                finally
                {
                    form.BeginInvoke((Action)delegate { form.Close(); });
                }
            });
            worker.IsBackground = true;
            worker.Start();
        };

        Application.Run(form);

        if (error != null)
        {
            throw new Exception(error.Message, error);
        }
    }
}
