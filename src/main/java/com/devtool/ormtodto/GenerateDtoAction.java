package com.devtool.ormtodto;

import com.devtool.ormtodto.generator.DtoGenerator;
import com.devtool.ormtodto.model.ModelInfo;
import com.devtool.ormtodto.validation.Validators;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;

import java.awt.datatransfer.StringSelection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class GenerateDtoAction extends AnAction {

    @Override
    public void update(AnActionEvent e) {
        e.getPresentation().setEnabledAndVisible(e.getData(CommonDataKeys.EDITOR) != null);
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        Project project = e.getData(CommonDataKeys.PROJECT);
        if (editor == null || project == null) return;

        String selected = editor.getSelectionModel().getSelectedText();
        String code = (selected != null && !selected.isEmpty())
                ? selected
                : editor.getDocument().getText();

        ModelInfo model = (selected != null && !selected.isEmpty())
                ? ModelParser.parse(code)
                : ModelParser.parseAtCaret(code, editor.getCaretModel().getOffset());

        if (model == null || model.fields.isEmpty()) {
            Messages.showWarningDialog(project,
                    "没有找到可解析的模型类。\n请选中模型类代码，或把光标放在模型类内部。\n\n"
                            + "已支持：SQLAlchemy 2.0 / 1.x、Django ORM、Tortoise ORM、Peewee、SQLModel、dataclass。",
                    "ORM 转 Pydantic DTO");
            return;
        }

        String suggestedName = model.className + "ResponseDto";

        String initialDir = null;
        VirtualFile vf = e.getData(CommonDataKeys.VIRTUAL_FILE);
        if (vf != null) {
            VirtualFile parent = vf.getParent();
            if (parent != null) initialDir = parent.getPath();
        }
        DtoDialog dialog = new DtoDialog(editor.getComponent(), model, suggestedName, initialDir);
        DtoDialog.Result result = dialog.showDialog();
        if (result == null) return;

        String classNameError = Validators.validateClassName(result.dtoClassName);
        if (classNameError != null) {
            Messages.showErrorDialog(project, classNameError, "ORM 转 Pydantic DTO");
            return;
        }

        String generated = DtoGenerator.generate(model, result.dtoClassName);

        if (result.toClipboard) {
            CopyPasteManager.getInstance().setContents(new StringSelection(generated));
            notify(project, "已生成 " + result.dtoClassName + "，并复制到剪贴板。");
        } else {
            String dirError = Validators.validateDirectory(result.targetDirectory);
            if (dirError != null) {
                Messages.showErrorDialog(project, dirError, "ORM 转 Pydantic DTO");
                return;
            }
            String fileNameError = Validators.validateFileName(result.fileName);
            if (fileNameError != null) {
                Messages.showErrorDialog(project, fileNameError, "ORM 转 Pydantic DTO");
                return;
            }
            String fileName = Validators.normalizeFileName(result.fileName);
            try {
                Path dir = Paths.get(result.targetDirectory);
                Files.createDirectories(dir);
                Path target = dir.resolve(fileName);
                Files.write(target, generated.getBytes(StandardCharsets.UTF_8));
                notify(project, "已生成 " + target.toAbsolutePath());
                try {
                    FileEditorManager.getInstance(project)
                            .openFile(com.intellij.openapi.vfs.LocalFileSystem.getInstance()
                                    .refreshAndFindFileByNioFile(target), true);
                } catch (Exception ignored) {

                }
            } catch (Exception ex) {
                Messages.showErrorDialog(project, "写入文件失败：" + ex.getMessage(), "ORM 转 Pydantic DTO");
            }
        }
    }

    private static void notify(Project project, String message) {
        try {
            NotificationGroupManager.getInstance()
                    .getNotificationGroup("ORM 转 DTO")
                    .createNotification(message, NotificationType.INFORMATION)
                    .notify(project);
        } catch (Exception ignored) {
            Messages.showInfoMessage(project, message, "ORM 转 Pydantic DTO");
        }
    }
}
