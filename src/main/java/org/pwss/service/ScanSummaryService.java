package org.pwss.service;

import org.pwss.exception.PWSSbaseException;
import org.pwss.exception.scan_summary.ChecksumSearchException;
import org.pwss.exception.scan_summary.FileSearchException;
import org.pwss.exception.scan_summary.GetMostRecentSummaryException;
import org.pwss.exception.scan_summary.GetSummaryForFileException;
import org.pwss.exception.scan_summary.GetSummaryForScanException;
import org.pwss.model.checksum.ChecksumSearchMode;
import org.pwss.model.checksum.HashAlgorithm;
import org.pwss.model.entity.File;
import org.pwss.model.entity.ScanSummary;
import org.pwss.model.request.scan_summary.GetFilesSearchRequest;
import org.pwss.model.request.scan_summary.GetSummaryForFileRequest;
import org.pwss.model.request.scan_summary.GetSummaryForScanRequest;
import org.pwss.model.request.scan_summary.SearchFilesByChecksumRequest;
import org.pwss.service.network.Endpoint;
import org.pwss.service.network.PwssHttpClient;
import org.pwss.util.JsonMapperProvider;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * The `ScanSummaryService` class sends requests to the backend and maps the HTTP status
 * codes to results or exceptions.
 * <p>
 * When the backend answers {@code 401 Unauthorized} (the session has expired),
 * the thrown exception is passed through
 * {@link PWSSbaseException#withLoginRedirect(PWSSbaseException)}, which sends the
 * user back to the login screen.
 */
public class ScanSummaryService {
    /**
     * An instance of the ObjectMapper used for JSON serialization and deserialization.
     */
    private final ObjectMapper objectMapper;

    /**
     * Constructs a new {@code ScanSummaryService} using the shared {@link ObjectMapper}
     * provided by {@link JsonMapperProvider}.
     */
    public ScanSummaryService() {
        this.objectMapper = JsonMapperProvider.get();
    }

    /**
     * Retrieves the most recent scan summary by sending a request to the SUMMARY_MOST_RECENT_SCAN endpoint.
     *
     * @return The most recent ScanSummary object if the request is successful.
     * @throws GetMostRecentSummaryException If the attempt to retrieve the most recent scan summary fails due to various reasons such as invalid credentials, no scan summaries found, or server error.
     * @throws ExecutionException            If an error occurs during the asynchronous execution of the request.
     * @throws InterruptedException          If the thread executing the request is interrupted.
     * @throws JacksonException              If an error occurs while processing JSON data.
     */
    public List<ScanSummary> getMostRecentSummary() throws GetMostRecentSummaryException, ExecutionException, InterruptedException {
        HttpResponse<String> response = PwssHttpClient.getInstance().request(Endpoint.SUMMARY_MOST_RECENT_SCAN, null);

        return switch (response.statusCode()) {
            case 200 -> List.of(objectMapper.readValue(response.body(), ScanSummary[].class));
            case 401 ->
                    throw PWSSbaseException.withLoginRedirect(new GetMostRecentSummaryException("Get most recent scan summary failed: User not authorized to perform this action."));
            case 404 ->
                    throw new GetMostRecentSummaryException("Get most recent scan summary failed: No scan summaries found.");
            case 500 ->
                    throw new GetMostRecentSummaryException("Get most recent scan summary failed: An error occurred on the server while attempting to retrieve the scan summary.");
            default -> null;
        };
    }

    /**
     * Retrieves scan summaries for a specific file by sending a request to the SUMMARY_FILE endpoint.
     *
     * @param fileId The ID of the file for which to retrieve scan summaries.
     * @return A list of ScanSummary objects associated with the specified file ID if the request is successful.
     * @throws GetSummaryForFileException If the attempt to retrieve scan summaries for the specified file fails due to various reasons such as invalid credentials, no scan summaries found, invalid file ID, or server error.
     * @throws ExecutionException         If an error occurs during the asynchronous execution of the request.
     * @throws InterruptedException       If the thread executing the request is interrupted.
     * @throws JacksonException           If an error occurs while processing JSON data.
     */
    public List<ScanSummary> getSummaryForFile(long fileId) throws GetSummaryForFileException, ExecutionException, InterruptedException {
        String body = objectMapper.writeValueAsString(new GetSummaryForFileRequest(fileId));
        HttpResponse<String> response = PwssHttpClient.getInstance().request(Endpoint.SUMMARY_FILE, body);

        return switch (response.statusCode()) {
            case 200 -> List.of(objectMapper.readValue(response.body(), ScanSummary[].class));
            case 400 ->
                    throw new GetSummaryForFileException("Get summaries for file failed: The provided file ID is invalid.");
            case 401 ->
                    throw PWSSbaseException.withLoginRedirect(new GetSummaryForFileException("Get summaries for file failed: User not authorized to perform this action."));
            case 404 ->
                    throw new GetSummaryForFileException("Get summaries for file failed: No scan summaries found for the specified file.");
            case 500 ->
                    throw new GetSummaryForFileException("Get summaries for file failed: An error occurred on the server while attempting to retrieve the scan summaries.");
            default -> null;
        };
    }

    /**
     * Searches for files based on a query string by sending a request to the SUMMARY_FILE_SEARCH endpoint.
     *
     * @param queryString The search query string used to find files.
     * @param ascending   A boolean indicating whether the search results should be sorted in ascending order.
     * @return A list of File objects that match the search criteria if the request is successful.
     * @throws FileSearchException  If the attempt to search for files fails due to various reasons such as invalid credentials, invalid search parameters, or server error.
     * @throws ExecutionException   If an error occurs during the asynchronous execution of the request.
     * @throws InterruptedException If the thread executing the request is interrupted.
     * @throws JacksonException     If an error occurs while processing JSON data.
     */
    public List<File> searchFiles(String queryString, boolean ascending) throws FileSearchException, ExecutionException, InterruptedException {
        String body = objectMapper.writeValueAsString(new GetFilesSearchRequest(queryString, 1000, "basename", ascending));
        HttpResponse<String> response = PwssHttpClient.getInstance().request(Endpoint.SUMMARY_FILE_SEARCH, body);

        return switch (response.statusCode()) {
            case 200 -> List.of(objectMapper.readValue(response.body(), File[].class));
            case 400 ->
                    throw new FileSearchException("Search files failed: The provided search parameters are invalid.");
            case 401 ->
                    throw PWSSbaseException.withLoginRedirect(new FileSearchException("Search files failed: User not authorized to perform this action."));
            case 404 -> List.of();
            case 500 ->
                    throw new FileSearchException("Search files failed: An error occurred on the server while attempting to search for files.");
            default -> null;
        };
    }


    /**
     * Searches for files by checksum by sending a request to the SUMMARY_FILE_SEARCH_CHECKSUM endpoint.
     * Several files can share one checksum; the backend lists each file once, ordered by path.
     *
     * @param checksum   The checksum to search for, lowercase hex without an algorithm prefix.
     * @param searchMode {@link ChecksumSearchMode#ALL_HASHES} to match every hash algorithm (slower), or
     *                   {@link ChecksumSearchMode#SINGLE_HASH} to match only {@code algorithm} (faster).
     * @param algorithm  The algorithm to match in single hash mode; ignored (sent as null) in all hashes mode.
     * @return A list of File objects whose checksum matches; empty if none match.
     * @throws ChecksumSearchException If the search fails, for example because the checksum is invalid,
     *                                 the user is not authorized or the server failed.
     * @throws ExecutionException      If an error occurs during the asynchronous execution of the request.
     * @throws InterruptedException    If the thread executing the request is interrupted.
     * @throws JacksonException        If an error occurs while processing JSON data.
     */
    public List<File> searchFilesByChecksum(String checksum, ChecksumSearchMode searchMode, HashAlgorithm algorithm)
            throws ChecksumSearchException, ExecutionException, InterruptedException {
        HashAlgorithm requestAlgorithm = searchMode == ChecksumSearchMode.SINGLE_HASH ? algorithm : null;
        String body = objectMapper.writeValueAsString(
                new SearchFilesByChecksumRequest(checksum, searchMode, requestAlgorithm, 1000));
        HttpResponse<String> response = PwssHttpClient.getInstance().request(Endpoint.SUMMARY_FILE_SEARCH_CHECKSUM, body);

        return switch (response.statusCode()) {
            case 200 -> List.of(objectMapper.readValue(response.body(), File[].class));
            case 400 ->
                    throw new ChecksumSearchException("Checksum search failed: The checksum or search options are invalid.");
            case 401 ->
                    throw PWSSbaseException.withLoginRedirect(new ChecksumSearchException("Checksum search failed: User not authorized to perform this action."));
            case 404 -> {
                if (response.body() == null || response.body().isBlank()) {
                    yield List.of();
                }
                throw new ChecksumSearchException("Checksum search failed: No elements found");
            }
            case 500 ->
                    throw new ChecksumSearchException("Checksum search failed: An error occurred on the server while attempting to search for files.");
            default ->
                    throw new ChecksumSearchException("Checksum search failed: Unexpected response from the server (" + response.statusCode() + ").");
        };
    }


    /**
     * Retrieves the scan summaries associated with the specified scan ID.
     *
     * @param scanId The ID of the scan for which to retrieve summaries.
     * @return A list of {@link ScanSummary} objects associated with the specified scan.
     * @throws GetSummaryForScanException If the scan ID is invalid, the user is not authorized,no scan summaries are found, or the server fails to retrieve the summaries.
     * @throws ExecutionException         If an error occurs during request execution.
     * @throws InterruptedException       If the request execution is interrupted.
     * @throws JacksonException           If an error occurs while serializing the request or deserializing the response.
     */
    public List<ScanSummary> getScanSummaryForScan(long scanId) throws GetSummaryForScanException, ExecutionException, InterruptedException {

        String body = objectMapper.writeValueAsString(new GetSummaryForScanRequest(scanId));
        HttpResponse<String> response = PwssHttpClient.getInstance().request(Endpoint.SUMMARY_SCAN, body);

        return switch (response.statusCode()) {
            case 200 -> List.of(objectMapper.readValue(response.body(), ScanSummary[].class));
            case 400 ->
                    throw new GetSummaryForScanException("Get summaries for scan failed: The provided scan ID is invalid.");
            case 401 ->
                    throw PWSSbaseException.withLoginRedirect(new GetSummaryForScanException("Get summaries for scan failed: User not authorized to perform this action."));
            case 404 ->
                    throw new GetSummaryForScanException("Get summaries for scan failed: No scan summaries found for the specified file.");
            case 500 ->
                    throw new GetSummaryForScanException("Get summaries for scan failed: An error occurred on the server while attempting to retrieve the scan summaries.");
            default -> null;
        };
    }
}
