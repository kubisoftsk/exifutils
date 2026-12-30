package sk.kubisoft.exifutils.cli;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import sk.kubisoft.exifutils.core.analysis.MediaAnalyzer;
import sk.kubisoft.exifutils.core.analysis.MediaTypeDetector;
import sk.kubisoft.exifutils.core.config.ConfigService;
import sk.kubisoft.exifutils.core.file.FileExplorer;
import sk.kubisoft.exifutils.core.file.FileFilter;
import sk.kubisoft.exifutils.core.file.FileMover;
import sk.kubisoft.exifutils.core.file.FileNameAnalyzer;
import sk.kubisoft.exifutils.core.file.FileService;
import sk.kubisoft.exifutils.core.file.FileSortOrder;
import sk.kubisoft.exifutils.core.file.MoveAction;
import sk.kubisoft.exifutils.core.file.conflict.DuplicatePreProcessor;
import sk.kubisoft.exifutils.core.logging.Console;
import sk.kubisoft.exifutils.core.media.AnalyzedMediaFile;
import sk.kubisoft.exifutils.core.media.MediaDateTime;
import sk.kubisoft.exifutils.core.media.MediaFile;
import sk.kubisoft.exifutils.core.media.MediaFileNameUtils;
import sk.kubisoft.exifutils.core.media.MediaType;
import sk.kubisoft.exifutils.core.metadata.ExifDateSetter;
import sk.kubisoft.exifutils.rename.RenameCommand;
import sk.kubisoft.exifutils.rename.RenameCommandInput;
import sk.kubisoft.exifutils.setdate.SetDateCommand;
import sk.kubisoft.exifutils.setdate.SetDateCommandInput;
import sk.kubisoft.exifutils.shiftdate.ShiftDateCommand;
import sk.kubisoft.exifutils.shiftdate.ShiftDateCommandInput;

import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BareFileNameTest {

    @ParameterizedTest
    @ValueSource(strings = {"rename", "set-date", "shift-date"})
    void renamesFileInCurrentDirectory(String command) {
        Path file = Path.of("p.jpg");
        String[] args = {file.toString()};
        var files = mock(FileService.class);
        when(files.exists(file)).thenReturn(true);
        when(files.isReadable(file)).thenReturn(true);
        var detector = mock(MediaTypeDetector.class);
        when(detector.detectMediaType(file)).thenReturn(MediaType.IMAGE);
        var config = mock(ConfigService.class);
        var explorer = new FileExplorer(files, detector, config);
        var console = mock(Console.class);
        when(console.confirmAction(any())).thenReturn(true);
        var names = mock(MediaFileNameUtils.class);
        when(names.createNewName(any())).thenReturn("renamed.jpg");
        var analyzer = mock(MediaAnalyzer.class);
        var date = LocalDateTime.of(2021, 1, 1, 10, 0);
        when(analyzer.analyze(anyList(), any())).thenAnswer(invocation -> {
            List<MediaFile> inputs = invocation.getArgument(0);
            return List.of(new AnalyzedMediaFile(inputs.getFirst().getOriginalPath(), MediaType.IMAGE,
                    Map.of(), new MediaDateTime(date, ZoneOffset.UTC)));
        });
        var setter = mock(ExifDateSetter.class);
        var conflicts = new DuplicatePreProcessor(mock(FileExplorer.class));
        var mover = mock(FileMover.class);

        switch (command) {
            case "rename" -> new RenameCommand(explorer, names, analyzer, conflicts, mover, console, setter)
                    .execute(new RenameCommandInput(args, null, false, null, null, FileSortOrder.NAME, FileFilter.NONE));
            case "set-date" -> new SetDateCommand(console, config, mock(FileNameAnalyzer.class), analyzer,
                    explorer, setter, names, conflicts, mover).execute(new SetDateCommandInput(args, null, date,
                    ZoneOffset.UTC, true, false, false, null, FileSortOrder.NAME, FileFilter.NONE));
            case "shift-date" -> new ShiftDateCommand(console, explorer, setter, analyzer, names, conflicts, mover)
                    .execute(new ShiftDateCommandInput(args, Duration.ofSeconds(1), true, null, FileSortOrder.NAME, FileFilter.NONE));
        }

        verify(mover).moveFiles(List.of(new MoveAction(file.toAbsolutePath(), Path.of("renamed.jpg").toAbsolutePath())));
    }
}
